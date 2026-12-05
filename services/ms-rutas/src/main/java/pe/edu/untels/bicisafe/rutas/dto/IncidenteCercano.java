package pe.edu.untels.bicisafe.rutas.dto;

import java.time.Instant;
import java.util.UUID;

/** Incidente vigente cerca de la ruta, tal como lo publica ms-incidentes (solo los campos que usa la SPA). */
public record IncidenteCercano(
        UUID id,
        Categoria categoria,
        String titulo,
        String descripcion,
        String ubicacionTexto,
        double latitud,
        double longitud,
        String fotoUrl,
        String estado,
        Integer confirmaciones,
        Integer votosRequeridos,
        Long antiguedadMinutos,
        Long minutosRestantes,
        Instant fechaCreacion) {

    public record Categoria(String codigo, String nombre, String icono) {
    }
}
