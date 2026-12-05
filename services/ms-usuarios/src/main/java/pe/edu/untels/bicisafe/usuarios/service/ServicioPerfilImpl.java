package pe.edu.untels.bicisafe.usuarios.service;

import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaUsuario;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRecuperacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.TokenVerificacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

@Service
public class ServicioPerfilImpl implements ServicioPerfil {

    private final UsuarioRepository usuarios;
    private final TokenVerificacionRepository tokensVerificacion;
    private final TokenRecuperacionRepository tokensRecuperacion;
    private final RegistroEventos eventos;

    public ServicioPerfilImpl(UsuarioRepository usuarios, TokenVerificacionRepository tokensVerificacion,
                              TokenRecuperacionRepository tokensRecuperacion, RegistroEventos eventos) {
        this.usuarios = usuarios;
        this.tokensVerificacion = tokensVerificacion;
        this.tokensRecuperacion = tokensRecuperacion;
        this.eventos = eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaUsuario obtener(UUID usuarioId) {
        return RespuestaUsuario.desde(buscar(usuarioId));
    }

    @Override
    @Transactional
    public RespuestaUsuario actualizarNombre(UUID usuarioId, String nombre) {
        Usuario usuario = buscar(usuarioId);
        usuario.cambiarNombre(nombre.trim());
        return RespuestaUsuario.desde(usuario);
    }

    @Override
    @Transactional
    public void eliminarCuenta(UUID usuarioId) {
        Usuario usuario = buscar(usuarioId);
        tokensVerificacion.eliminarDeUsuario(usuarioId);
        tokensRecuperacion.eliminarDeUsuario(usuarioId);
        usuarios.delete(usuario);
        // ms-alertas borra las rutas guardadas y la copia del correo de este usuario.
        eventos.registrar(TiposEvento.CUENTA_ELIMINADA, TiposEvento.DESTINO_ALERTAS,
                Map.of("usuarioId", usuarioId.toString()));
    }

    private Usuario buscar(UUID usuarioId) {
        return usuarios.findById(usuarioId)
                .orElseThrow(() -> new NoEncontradoExcepcion("No existe una cuenta con el usuario indicado."));
    }
}
