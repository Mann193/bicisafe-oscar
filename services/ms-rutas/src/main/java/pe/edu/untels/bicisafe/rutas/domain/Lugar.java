package pe.edu.untels.bicisafe.rutas.domain;

/** Lugar de Lima Metropolitana devuelto por la geocodificación (HU-05). */
public record Lugar(String nombre, String distrito, double latitud, double longitud) {
}
