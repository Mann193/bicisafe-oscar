package pe.edu.untels.bicisafe.incidentes.dto;

import java.time.Instant;
import java.util.UUID;

public record ParametroResponse(String clave, int valor, String descripcion, int valorMinimo, int valorMaximo,
                                UUID actualizadoPor, Instant fechaActualizacion) {
}
