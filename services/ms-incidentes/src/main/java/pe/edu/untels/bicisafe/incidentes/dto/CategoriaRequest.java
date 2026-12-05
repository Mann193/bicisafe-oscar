package pe.edu.untels.bicisafe.incidentes.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta o edición de una categoría (HU-19): cada categoría define su vigencia e icono. */
public record CategoriaRequest(
        @NotBlank(message = "Indica el código.")
        @Pattern(regexp = "[A-Z_]{3,30}", message = "El código usa mayúsculas y guion bajo (3 a 30).")
        String codigo,
        @NotBlank(message = "Indica el nombre.") @Size(max = 60) String nombre,
        @NotBlank(message = "Indica el icono.") @Size(max = 40) String icono,
        @Min(value = 15, message = "La vigencia mínima es 15 minutos.")
        @Max(value = 10080, message = "La vigencia máxima es 7 días.")
        int vigenciaMinutos,
        boolean activa) {
}
