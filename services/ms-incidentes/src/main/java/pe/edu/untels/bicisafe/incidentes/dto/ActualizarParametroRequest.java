package pe.edu.untels.bicisafe.incidentes.dto;

import jakarta.validation.constraints.NotNull;

public record ActualizarParametroRequest(@NotNull(message = "Indica el nuevo valor.") Integer valor) {
}
