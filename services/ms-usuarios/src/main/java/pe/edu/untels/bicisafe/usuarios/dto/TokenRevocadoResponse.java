package pe.edu.untels.bicisafe.usuarios.dto;

import java.time.Instant;

/** Solo el identificador del token: por sí solo no sirve para autenticarse. */
public record TokenRevocadoResponse(String jti, Instant expira) {
}
