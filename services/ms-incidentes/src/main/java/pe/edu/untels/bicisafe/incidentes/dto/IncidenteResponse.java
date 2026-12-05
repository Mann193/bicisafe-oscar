package pe.edu.untels.bicisafe.incidentes.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Vista pública de un incidente: sin datos del autor (R5). Los campos {@code miVoto},
 * {@code reportadoPorMi} y {@code esMio} solo se llenan si quien consulta inició sesión.
 */
public record IncidenteResponse(
        UUID id,
        CategoriaResponse categoria,
        String titulo,
        String descripcion,
        String ubicacionTexto,
        String distrito,
        double latitud,
        double longitud,
        String fotoUrl,
        String estado,
        int confirmaciones,
        int marcasYaNoExiste,
        int votosRequeridos,
        long minutosRestantes,
        long antiguedadMinutos,
        Instant fechaCreacion,
        String miVoto,
        boolean reportadoPorMi,
        boolean esMio) {
}
