package pe.edu.untels.bicisafe.usuarios.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.TokenVerificacion;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaMensaje;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRegistro;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenVerificacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

@Service
public class ServicioRegistroImpl implements ServicioRegistro {

    private final UsuarioRepository usuarios;
    private final TokenVerificacionRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final RegistroEventos eventos;
    private final EnlacesFrontend enlaces;

    public ServicioRegistroImpl(UsuarioRepository usuarios, TokenVerificacionRepository tokens,
                                PasswordEncoder passwordEncoder, RegistroEventos eventos, EnlacesFrontend enlaces) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.eventos = eventos;
        this.enlaces = enlaces;
    }

    @Override
    @Transactional
    public RespuestaMensaje registrar(SolicitudRegistro solicitud) {
        String correo = solicitud.correo().trim().toLowerCase();
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoExcepcion("correo", "Este correo ya está registrado. Inicia sesión o usa otro correo.");
        }
        Usuario usuario = Usuario.nuevoPendiente(correo, passwordEncoder.encode(solicitud.password()),
                solicitud.nombre().trim());
        usuarios.save(usuario);
        TokenVerificacion token = TokenVerificacion.generar(usuario, Instant.now());
        tokens.save(token);

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("usuarioId", usuario.getId().toString());
        datos.put("correo", usuario.getCorreo());
        datos.put("nombre", usuario.getNombre());
        datos.put("enlace", enlaces.verificacion(token.getToken()));
        eventos.registrar(TiposEvento.USUARIO_REGISTRADO, TiposEvento.DESTINO_ALERTAS, datos);
        return new RespuestaMensaje("Registro exitoso. Te enviamos un correo para confirmar tu cuenta.");
    }

    @Override
    @Transactional
    public RespuestaMensaje verificarCorreo(String valor) {
        TokenVerificacion token = tokens.findByToken(valor)
                .orElseThrow(() -> new SolicitudInvalidaExcepcion("El enlace de verificación no es válido o ya fue usado."));
        Instant ahora = Instant.now();
        if (token.estaUsado()) {
            throw new SolicitudInvalidaExcepcion(
                    "El enlace de verificación no es válido o ya fue usado. Intenta iniciar sesión.");
        }
        if (token.haExpirado(ahora)) {
            throw new SolicitudInvalidaExcepcion(
                    "El enlace de verificación expiró. Regístrate de nuevo para recibir otro correo.");
        }
        token.getUsuario().activar(ahora);
        token.marcarUsado(ahora);
        return new RespuestaMensaje("¡Correo confirmado! Tu cuenta está activa. Ya puedes iniciar sesión.");
    }
}
