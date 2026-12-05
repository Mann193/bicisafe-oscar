package pe.edu.untels.bicisafe.incidentes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Reporte de incidente inapropiado (HU-14). */
public record ReporteAbusoRequest(
        @NotBlank(message = "Indica el motivo.") String motivo,
        @Size(max = 200, message = "El comentario no puede exceder 200 caracteres.") String comentario) {
}
