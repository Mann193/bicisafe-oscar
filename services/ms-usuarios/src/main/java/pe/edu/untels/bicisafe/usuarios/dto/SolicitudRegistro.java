package pe.edu.untels.bicisafe.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del formulario de registro (HU-01). */
public record SolicitudRegistro(
        @NotBlank(message = "Ingresa tu correo electrónico.")
        @Email(message = "Ingresa un correo electrónico válido.")
        String correo,
        @NotBlank(message = "Ingresa una contraseña.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener al menos 8 caracteres.")
        String password,
        @NotBlank(message = "Ingresa tu nombre.")
        @Size(max = 120, message = "El nombre es demasiado largo.")
        String nombre) {
}
