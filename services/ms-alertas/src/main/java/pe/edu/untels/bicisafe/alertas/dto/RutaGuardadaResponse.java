package pe.edu.untels.bicisafe.alertas.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RutaGuardadaResponse(
        UUID id,
        String nombre,
        String origenNombre,
        String destinoNombre,
        double latOrigen,
        double lngOrigen,
        double latDestino,
        double lngDestino,
        double distanciaKm,
        long duracionMin,
        boolean alertasActivas,
        List<double[]> puntos,
        Instant fechaCreacion) {
}
