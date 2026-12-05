package pe.edu.untels.bicisafe.rutas.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.rutas.domain.Lugar;
import pe.edu.untels.bicisafe.rutas.domain.Punto;
import pe.edu.untels.bicisafe.rutas.domain.Ruta;
import pe.edu.untels.bicisafe.rutas.dto.LugarResponse;
import pe.edu.untels.bicisafe.rutas.dto.RutaResponse;

/**
 * Calcula la ruta con el proveedor (con caché) y hace una sola llamada a ms-incidentes con
 * la geometría completa de la ruta (Tabla 7). Si ms-incidentes falla, la ruta sigue saliendo.
 */
@Service
public class RutaServiceImpl implements RutaService {

    static final String AVISO_SIN_INCIDENTES =
            "No pudimos consultar los incidentes en este momento. La ruta se muestra sin ellos.";
    private static final int LONGITUD_MINIMA_BUSQUEDA = 3;
    private static final double METROS_MINIMOS_ENTRE_PUNTOS = 50;
    private static final int MAXIMO_PUNTOS_CONSULTA = 300;

    private final ProveedorRutas proveedorRutas;
    private final ProveedorIncidentes proveedorIncidentes;
    private final int limiteSugerencias;
    private final double radioIncidentes;

    public RutaServiceImpl(ProveedorRutas proveedorRutas, ProveedorIncidentes proveedorIncidentes,
                           @Value("${bicisafe.rutas.limite-sugerencias:6}") int limiteSugerencias,
                           @Value("${bicisafe.rutas.radio-incidentes-metros:150}") double radioIncidentes) {
        this.proveedorRutas = proveedorRutas;
        this.proveedorIncidentes = proveedorIncidentes;
        this.limiteSugerencias = limiteSugerencias;
        this.radioIncidentes = radioIncidentes;
    }

    @Override
    public RutaResponse calcular(double latOrigen, double lngOrigen, double latDestino, double lngDestino) {
        Punto origen = Punto.de(latOrigen, lngOrigen).redondeado();
        Punto destino = Punto.de(latDestino, lngDestino).redondeado();
        if (distanciaMetros(origen, destino) < METROS_MINIMOS_ENTRE_PUNTOS) {
            throw new SolicitudInvalidaExcepcion("El origen y el destino deben ser lugares distintos.");
        }
        Ruta ruta = proveedorRutas.calcularRutaCiclista(origen, destino);
        List<double[]> recorrido = ruta.recorrido().stream()
                .map(p -> new double[] {p.latitud(), p.longitud()})
                .toList();
        String polilinea = Polilinea.codificar(Polilinea.simplificar(recorrido, MAXIMO_PUNTOS_CONSULTA));
        ProveedorIncidentes.ResultadoIncidentes incidentes = proveedorIncidentes.cercanos(polilinea, radioIncidentes);
        return new RutaResponse(redondear(ruta.distanciaKm()), ruta.duracionMin(), recorrido,
                redondear(ruta.elevacionGanadaMetros()), redondear(ruta.elevacionPerdidaMetros()),
                ruta.perfilElevacion(), incidentes.incidentes(), incidentes.disponible(),
                incidentes.disponible() ? null : AVISO_SIN_INCIDENTES);
    }

    @Override
    public List<LugarResponse> buscarLugares(String texto) {
        if (texto == null || texto.trim().length() < LONGITUD_MINIMA_BUSQUEDA) {
            return List.of();
        }
        return proveedorRutas.buscarLugares(texto.trim().toLowerCase(), limiteSugerencias).stream()
                .limit(limiteSugerencias)
                .map(RutaServiceImpl::aRespuesta)
                .toList();
    }

    @Override
    public LugarResponse lugarEn(double latitud, double longitud) {
        return aRespuesta(proveedorRutas.lugarEn(Punto.de(latitud, longitud).redondeado()));
    }

    private static LugarResponse aRespuesta(Lugar lugar) {
        return new LugarResponse(lugar.nombre(), lugar.distrito(), lugar.latitud(), lugar.longitud());
    }

    static double distanciaMetros(Punto a, Punto b) {
        double r = 6_371_000;
        double dLat = Math.toRadians(b.latitud() - a.latitud());
        double dLng = Math.toRadians(b.longitud() - a.longitud());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.latitud())) * Math.cos(Math.toRadians(b.latitud()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
    }

    private static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
