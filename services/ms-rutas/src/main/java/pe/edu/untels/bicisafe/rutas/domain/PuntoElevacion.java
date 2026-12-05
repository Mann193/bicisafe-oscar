package pe.edu.untels.bicisafe.rutas.domain;

/** Punto del perfil de elevación: distancia acumulada (km) frente a altitud (m) (HU-08). */
public record PuntoElevacion(double distanciaKm, double elevacionMetros, double latitud, double longitud) {
}
