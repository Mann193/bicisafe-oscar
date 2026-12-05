package pe.edu.untels.bicisafe.incidentes.dto;

import jakarta.validation.constraints.NotNull;
import pe.edu.untels.bicisafe.incidentes.domain.TipoVoto;

/** Voto sobre un incidente: CONFIRMAR (HU-12) o YA_NO_EXISTE (HU-13). */
public record VotoRequest(@NotNull(message = "Indica el tipo de voto.") TipoVoto tipo) {
}
