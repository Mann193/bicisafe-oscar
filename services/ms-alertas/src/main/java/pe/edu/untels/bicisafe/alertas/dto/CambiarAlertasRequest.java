package pe.edu.untels.bicisafe.alertas.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarAlertasRequest(@NotNull Boolean activas) {
}
