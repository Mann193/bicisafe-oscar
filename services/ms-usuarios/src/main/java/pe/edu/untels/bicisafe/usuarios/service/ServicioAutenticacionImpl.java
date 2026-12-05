package pe.edu.untels.bicisafe.usuarios.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.NoAutenticadoExcepcion;
import pe.edu.untels.bicisafe.commons.error.ProhibidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.EstadoUsuario;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRecuperacion;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaAutenticacion;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaTokenServicio;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaUsuario;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudLogin;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRecuperarPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRestablecerPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudTokenServicio;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRecuperacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;
import pe.edu.untels.bicisafe.usuarios.seguridad.ClavesFirma;
import pe.edu.untels.bicisafe.usuarios.seguridad.EmisorJwt;

@Service
public class ServicioAutenticacionImpl implements ServicioAutenticacion {

    private static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos.";

    private final UsuarioRepository usuarios;
    private final TokenRecuperacionRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final EmisorJwt emisorJwt;
    private final ClavesFirma claves;
    private final RegistroEventos eventos;
    private final EnlacesFrontend enlaces;
    private final String secretoServicios;
    private final Set<String> serviciosPermitidos;

    public ServicioAutenticacionImpl(UsuarioRepository usuarios, TokenRecuperacionRepository tokens,
                                     PasswordEncoder passwordEncoder, EmisorJwt emisorJwt, ClavesFirma claves,
                                     RegistroEventos eventos, EnlacesFrontend enlaces,
                                     @Value("${bicisafe.servicio.secreto:}") String secretoServicios,
                                     @Value("${bicisafe.servicios-permitidos:gateway,ms-rutas,ms-incidentes,ms-alertas}")
                                     Set<String> serviciosPermitidos) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.emisorJwt = emisorJwt;
        this.claves = claves;
        this.eventos = eventos;
        this.enlaces = enlaces;
        this.secretoServicios = secretoServicios;
        this.serviciosPermitidos = serviciosPermitidos;
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaAutenticacion iniciarSesion(SolicitudLogin solicitud) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(solicitud.correo().trim().toLowerCase())
                .orElseThrow(() -> new NoAutenticadoExcepcion(CREDENCIALES_INVALIDAS));
        if (!passwordEncoder.matches(solicitud.password(), usuario.getHashPassword())
                || usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
            // Mismo mensaje para correo inexistente, contraseña errónea o cuenta bloqueada (HU-02).
            throw new NoAutenticadoExcepcion(CREDENCIALES_INVALIDAS);
        }
        if (usuario.getEstado() == EstadoUsuario.PENDIENTE_VERIFICACION) {
            throw new ProhibidoExcepcion(
                    "Debes confirmar tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada.");
        }
        String token = emisorJwt.tokenDeUsuario(usuario.getId(), usuario.getRol().name(), usuario.getReputacion());
        return new RespuestaAutenticacion(token, "Bearer", emisorJwt.vigenciaUsuarioMinutos(),
                RespuestaUsuario.desde(usuario));
    }

    @Override
    @Transactional
    public void solicitarRecuperacion(SolicitudRecuperarPassword solicitud) {
        usuarios.findByCorreoIgnoreCase(solicitud.correo().trim().toLowerCase())
                .filter(u -> u.getEstado() != EstadoUsuario.BLOQUEADO)
                .ifPresent(usuario -> {
                    TokenRecuperacion token = TokenRecuperacion.generar(usuario, Instant.now());
                    tokens.save(token);
                    Map<String, Object> datos = new LinkedHashMap<>();
                    datos.put("usuarioId", usuario.getId().toString());
                    datos.put("correo", usuario.getCorreo());
                    datos.put("nombre", usuario.getNombre());
                    datos.put("enlace", enlaces.recuperacion(token.getToken()));
                    eventos.registrar(TiposEvento.RECUPERACION_SOLICITADA, TiposEvento.DESTINO_ALERTAS, datos);
                });
        // Si el correo no existe no se informa, para no revelar qué cuentas existen.
    }

    @Override
    @Transactional
    public void restablecerPassword(SolicitudRestablecerPassword solicitud) {
        TokenRecuperacion token = tokens.findByToken(solicitud.token())
                .orElseThrow(() -> new SolicitudInvalidaExcepcion(
                        "El enlace de recuperación no es válido o ya fue utilizado."));
        Instant ahora = Instant.now();
        if (token.estaUsado()) {
            throw new SolicitudInvalidaExcepcion("El enlace de recuperación ya fue utilizado. Solicita uno nuevo.");
        }
        if (token.haExpirado(ahora)) {
            throw new SolicitudInvalidaExcepcion(
                    "El enlace de recuperación ha expirado. Los enlaces tienen una vigencia de 15 minutos.");
        }
        token.getUsuario().cambiarPassword(passwordEncoder.encode(solicitud.nuevaPassword()));
        token.marcarUsado(ahora);
    }

    @Override
    public RespuestaTokenServicio emitirTokenServicio(SolicitudTokenServicio solicitud) {
        boolean secretoValido = !secretoServicios.isBlank() && MessageDigest.isEqual(
                secretoServicios.getBytes(StandardCharsets.UTF_8),
                solicitud.secreto().getBytes(StandardCharsets.UTF_8));
        if (!secretoValido || !serviciosPermitidos.contains(solicitud.servicio())) {
            throw new NoAutenticadoExcepcion("Credenciales de servicio inválidas.");
        }
        return new RespuestaTokenServicio(emisorJwt.tokenDeServicio(solicitud.servicio()),
                emisorJwt.vigenciaServicioSegundos());
    }

    @Override
    public Map<String, Object> clavePublica() {
        return claves.jwksPublico();
    }
}
