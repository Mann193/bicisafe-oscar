package pe.edu.untels.bicisafe.rutas.domain;

import java.util.List;

/** Ruta en bicicleta calculada por el proveedor (perfil cycling-regular, HU-07). */
public record Ruta(List<Punto> recorrido, double distanciaKm, long duracionMin, double elevacionGanadaMetros,
                   double elevacionPerdidaMetros, List<PuntoElevacion> perfilElevacion) {
}
