package pe.edu.untels.bicisafe.usuarios.service;

import java.util.UUID;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaUsuario;

/** Perfil del ciclista (HU-04) y eliminación de la cuenta (RNF-10). */
public interface ServicioPerfil {

    RespuestaUsuario obtener(UUID usuarioId);

    RespuestaUsuario actualizarNombre(UUID usuarioId, String nombre);

    void eliminarCuenta(UUID usuarioId);
}
