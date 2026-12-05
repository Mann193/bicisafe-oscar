package pe.edu.untels.bicisafe.incidentes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos de un reporte (HU-11). La ubicación es obligatoria y debe estar dentro de Lima
 * Metropolitana: se fija tocando el mapa o con la ubicación actual.
 */
public record IncidenteRequest(
        @NotBlank(message = "Elige una categoría.")
        String categoria,
        @NotBlank(message = "Escribe un título.")
        @Size(max = 120, message = "El título no puede exceder 120 caracteres.")
        String titulo,
        @NotBlank(message = "Describe el incidente.")
        @Size(max = 120, message = "La descripción no puede exceder 120 caracteres.")
        String descripcion,
        @NotBlank(message = "Indica la ubicación.")
        @Size(max = 200, message = "La ubicación no puede exceder 200 caracteres.")
        String ubicacionTexto,
        @Size(max = 80, message = "El distrito no puede exceder 80 caracteres.")
        String distrito,
        @NotNull(message = "Fija la ubicación en el mapa.")
        @DecimalMin(value = "-12.55", message = "La ubicación debe estar en Lima Metropolitana.")
        @DecimalMax(value = "-11.55", message = "La ubicación debe estar en Lima Metropolitana.")
        Double latitud,
        @NotNull(message = "Fija la ubicación en el mapa.")
        @DecimalMin(value = "-77.25", message = "La ubicación debe estar en Lima Metropolitana.")
        @DecimalMax(value = "-76.60", message = "La ubicación debe estar en Lima Metropolitana.")
        Double longitud) {
}
