package pe.edu.untels.bicisafe.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SolicitudLogin(
        @NotBlank(message = "Ingresa tu correo electrónico.")
        @Email(message = "Ingresa un correo electrónico válido.")
        String correo,
        @NotBlank(message = "Ingresa tu contraseña.")
        String password) {
}
