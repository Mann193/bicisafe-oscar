package pe.edu.untels.bicisafe.incidentes.dto;

import java.time.Instant;
import java.util.UUID;

public record CambioParametroResponse(String clave, int valorAnterior, int valorNuevo, UUID usuarioId, Instant fecha) {
}
