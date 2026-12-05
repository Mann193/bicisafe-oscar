package pe.edu.untels.bicisafe.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Edición del nombre visible (HU-04). */
public record SolicitudActualizarPerfil(
        @NotBlank(message = "Ingresa tu nombre.")
        @Size(max = 120, message = "El nombre es demasiado largo.")
        String nombre) {
}
