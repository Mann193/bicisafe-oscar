package pe.edu.untels.bicisafe.usuarios.dto;

import java.time.Instant;
import java.util.UUID;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;

/** Datos de la cuenta que ve su propio dueño (perfil, HU-04). */
public record RespuestaUsuario(UUID id, String correo, String nombre, String rol, String estado,
                               int reputacion, Instant fechaRegistro) {

    public static RespuestaUsuario desde(Usuario usuario) {
        return new RespuestaUsuario(usuario.getId(), usuario.getCorreo(), usuario.getNombre(),
                usuario.getRol().name(), usuario.getEstado().name(), usuario.getReputacion(),
                usuario.getFechaRegistro());
    }
}
