package pe.edu.untels.bicisafe.incidentes.dto;

import java.time.LocalDate;
import java.util.List;

/** Conteos por distrito, categoría y estado en un rango de fechas (HU-20). */
public record EstadisticasIncidentesResponse(
        LocalDate desde,
        LocalDate hasta,
        long total,
        List<Conteo> porDistrito,
        List<Conteo> porCategoria,
        List<Conteo> porEstado) {

    public record Conteo(String clave, long total) {
    }
}
