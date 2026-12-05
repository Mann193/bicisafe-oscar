package pe.edu.untels.bicisafe.rutas.dto;

import java.util.List;
import pe.edu.untels.bicisafe.rutas.domain.PuntoElevacion;

/**
 * Ruta con elevación e incidentes cercanos (HU-07 a HU-09). Si ms-incidentes no responde,
 * la ruta igual se entrega con {@code incidentesDisponibles=false} y un aviso (Tabla 7).
 */
public record RutaResponse(
        double distanciaKm,
        long duracionMin,
        List<double[]> puntoRecorrido,
        double elevacionGanadaMetros,
        double elevacionPerdidaMetros,
        List<PuntoElevacion> perfilElevacion,
        List<IncidenteCercano> incidentes,
        boolean incidentesDisponibles,
        String aviso) {
}
