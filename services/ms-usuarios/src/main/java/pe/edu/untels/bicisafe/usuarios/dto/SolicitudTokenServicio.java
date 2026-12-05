package pe.edu.untels.bicisafe.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record SolicitudTokenServicio(@NotBlank String servicio, @NotBlank String secreto) {
}
