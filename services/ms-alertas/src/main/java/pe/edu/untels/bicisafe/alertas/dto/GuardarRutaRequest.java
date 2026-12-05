package pe.edu.untels.bicisafe.alertas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Ruta a guardar (HU-16): nombre, origen, destino y trazado. */
public record GuardarRutaRequest(
        @NotBlank(message = "Ponle un nombre a la ruta.")
        @Size(max = 100, message = "El nombre no puede exceder 100 caracteres.")
        String nombre,
        @Size(max = 200) String origenNombre,
        @Size(max = 200) String destinoNombre,
        @PositiveOrZero double distanciaKm,
        @PositiveOrZero long duracionMin,
        @NotNull(message = "Falta el trazado de la ruta.")
        @Size(min = 2, max = 5000, message = "El trazado debe tener entre 2 y 5000 puntos.")
        List<double[]> puntos) {
}
