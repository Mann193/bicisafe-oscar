package pe.edu.untels.bicisafe.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolicitudRestablecerPassword(
        @NotBlank(message = "El enlace de recuperación no es válido.")
        String token,
        @NotBlank(message = "Ingresa la nueva contraseña.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener al menos 8 caracteres.")
        String nuevaPassword) {
}
