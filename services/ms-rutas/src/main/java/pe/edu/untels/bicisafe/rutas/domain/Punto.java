package pe.edu.untels.bicisafe.rutas.domain;

/** Punto geográfico (latitud, longitud) con elevación opcional en metros. */
public record Punto(double latitud, double longitud, Double elevacion) {

    public static Punto de(double latitud, double longitud) {
        return new Punto(latitud, longitud, null);
    }

    /** Redondeo a 5 decimales (~1 m): dos pedidos casi iguales comparten la misma entrada de caché. */
    public Punto redondeado() {
        return new Punto(Math.round(latitud * 1e5) / 1e5, Math.round(longitud * 1e5) / 1e5, elevacion);
    }
}
