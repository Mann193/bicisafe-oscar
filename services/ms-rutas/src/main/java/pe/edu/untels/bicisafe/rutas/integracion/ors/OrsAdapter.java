package pe.edu.untels.bicisafe.rutas.integracion.ors;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import pe.edu.untels.bicisafe.commons.error.ServicioExternoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.rutas.domain.Lugar;
import pe.edu.untels.bicisafe.rutas.domain.Punto;
import pe.edu.untels.bicisafe.rutas.domain.PuntoElevacion;
import pe.edu.untels.bicisafe.rutas.domain.Ruta;
import pe.edu.untels.bicisafe.rutas.service.ProveedorRutas;
import tools.jackson.databind.JsonNode;

/**
 * Adaptador de OpenRouteService (AD-11): rutas en bicicleta con elevación (perfil
 * cycling-regular) y geocodificación limitada a Lima Metropolitana. Usa caché Caffeine y
 * un tiempo de espera de 5 s; la clave de ORS solo existe en ms-rutas.
 */
@Component
public class OrsAdapter implements ProveedorRutas {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrsAdapter.class);
    private static final String PERFIL_CICLISTA = "cycling-regular";
    // Caja de Lima Metropolitana (lon mín, lat mín, lon máx, lat máx)
    private static final double[] LIMA = {-77.25, -12.55, -76.60, -11.55};
    private static final String NO_DISPONIBLE =
            "El servicio de cálculo de rutas no está disponible. Intenta de nuevo en unos momentos.";
    private static final String SIN_CUOTA = "Se alcanzó el límite de uso del servicio de rutas. Intenta más tarde.";
    private static final int PUNTOS_PERFIL = 60;

    private final RestClient cliente;

    @org.springframework.beans.factory.annotation.Autowired
    public OrsAdapter(RestClient.Builder constructor,
                      @Value("${bicisafe.ors.url-base:https://api.openrouteservice.org}") String urlBase,
                      @Value("${bicisafe.ors.clave:}") String clave,
                      @Value("${bicisafe.ors.tiempo-espera-ms:5000}") long tiempoEsperaMs) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(tiempoEsperaMs)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofMillis(tiempoEsperaMs));
        this.cliente = constructor.clone()
                .baseUrl(urlBase)
                .requestFactory(fabrica)
                .defaultHeader("Authorization", clave)
                .build();
    }

    /** Para pruebas: recibe un cliente ya configurado (URL base y clave). */
    public OrsAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    @Cacheable(cacheNames = "rutas")
    public Ruta calcularRutaCiclista(Punto origen, Punto destino) {
        JsonNode respuesta;
        try {
            respuesta = cliente.post()
                    .uri("/v2/directions/{perfil}/geojson", PERFIL_CICLISTA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PeticionRuta(List.of(
                            new double[] {origen.longitud(), origen.latitud()},
                            new double[] {destino.longitud(), destino.latitud()}), true))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw traducir(e);
        } catch (RestClientException e) {
            LOGGER.warn("ORS no respondió: {}", e.getMessage());
            throw new ServicioExternoExcepcion(NO_DISPONIBLE);
        }
        return mapearRuta(respuesta);
    }

    @Override
    @Cacheable(cacheNames = "lugares", key = "#texto + ':' + #limite")
    public List<Lugar> buscarLugares(String texto, int limite) {
        JsonNode respuesta;
        try {
            respuesta = cliente.get()
                    .uri(uri -> uri.path("/geocode/autocomplete")
                            .queryParam("text", texto)
                            .queryParam("boundary.rect.min_lon", LIMA[0])
                            .queryParam("boundary.rect.min_lat", LIMA[1])
                            .queryParam("boundary.rect.max_lon", LIMA[2])
                            .queryParam("boundary.rect.max_lat", LIMA[3])
                            .queryParam("boundary.country", "PE")
                            .queryParam("size", limite)
                            .queryParam("lang", "es")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw traducir(e);
        } catch (RestClientException e) {
            LOGGER.warn("Geocodificación de ORS no respondió: {}", e.getMessage());
            throw new ServicioExternoExcepcion("La búsqueda de lugares no está disponible. Intenta en unos segundos.");
        }
        List<Lugar> lugares = new ArrayList<>();
        for (JsonNode feature : respuesta.path("features")) {
            Lugar lugar = mapearLugar(feature);
            if (lugar != null && dentroDeLima(lugar.latitud(), lugar.longitud())) {
                lugares.add(lugar);
            }
        }
        return lugares;
    }

    @Override
    @Cacheable(cacheNames = "lugaresInversos")
    public Lugar lugarEn(Punto punto) {
        try {
            JsonNode respuesta = cliente.get()
                    .uri(uri -> uri.path("/geocode/reverse")
                            .queryParam("point.lon", punto.longitud())
                            .queryParam("point.lat", punto.latitud())
                            .queryParam("size", 1)
                            .queryParam("lang", "es")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
            Lugar lugar = mapearLugar(respuesta.path("features").path(0));
            if (lugar != null) {
                return new Lugar(lugar.nombre(), lugar.distrito(), punto.latitud(), punto.longitud());
            }
        } catch (RestClientException e) {
            LOGGER.warn("Geocodificación inversa de ORS falló: {}", e.getMessage());
        }
        // Sin dirección conocida: se devuelven las coordenadas para que el usuario igual pueda reportar.
        return new Lugar(String.format("%.5f, %.5f", punto.latitud(), punto.longitud()), null,
                punto.latitud(), punto.longitud());
    }

    private record PeticionRuta(List<double[]> coordinates, boolean elevation) {
    }

    private static Lugar mapearLugar(JsonNode feature) {
        if (feature == null || feature.isMissingNode()) {
            return null;
        }
        JsonNode coordenadas = feature.path("geometry").path("coordinates");
        JsonNode propiedades = feature.path("properties");
        String nombre = propiedades.path("label").asString(null);
        if (nombre == null || coordenadas.size() < 2) {
            return null;
        }
        String distrito = primero(propiedades, "locality", "localadmin", "county", "borough");
        return new Lugar(nombre, distrito, coordenadas.get(1).asDouble(), coordenadas.get(0).asDouble());
    }

    private static String primero(JsonNode propiedades, String... claves) {
        for (String clave : claves) {
            String valor = propiedades.path(clave).asString(null);
            if (valor != null && !valor.isBlank()) {
                return valor;
            }
        }
        return null;
    }

    private static boolean dentroDeLima(double lat, double lng) {
        return lng >= LIMA[0] && lng <= LIMA[2] && lat >= LIMA[1] && lat <= LIMA[3];
    }

    private RuntimeException traducir(RestClientResponseException e) {
        String cuerpo = e.getResponseBodyAsString();
        if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS || cuerpo.toLowerCase().contains("quota")) {
            return new ServicioExternoExcepcion(SIN_CUOTA);
        }
        if (cuerpo.contains("2010") || cuerpo.contains("2009")) {
            if (cuerpo.contains("coordinate 0")) {
                return new SolicitudInvalidaExcepcion(
                        "No se encontró una vía ciclable cerca del origen. Elige un punto sobre una calle de Lima.");
            }
            if (cuerpo.contains("coordinate 1")) {
                return new SolicitudInvalidaExcepcion(
                        "No se encontró una vía ciclable cerca del destino. Elige un punto sobre una calle de Lima.");
            }
            return new SolicitudInvalidaExcepcion("No se encontró una ruta en bicicleta entre esos puntos.");
        }
        LOGGER.warn("ORS rechazó la petición: {} {}", e.getStatusCode(), cuerpo);
        return new ServicioExternoExcepcion(NO_DISPONIBLE);
    }

    static Ruta mapearRuta(JsonNode respuesta) {
        JsonNode feature = respuesta == null ? null : respuesta.path("features").path(0);
        if (feature == null || feature.isMissingNode()) {
            throw new SolicitudInvalidaExcepcion("No se encontró una ruta en bicicleta entre esos puntos.");
        }
        JsonNode resumen = feature.path("properties").path("summary");
        double distanciaKm = resumen.path("distance").asDouble(0) / 1000.0;
        long duracionMin = Math.round(resumen.path("duration").asDouble(0) / 60.0);
        JsonNode propiedades = feature.path("properties");

        List<Punto> recorrido = new ArrayList<>();
        for (JsonNode c : feature.path("geometry").path("coordinates")) {
            Double altitud = c.size() > 2 ? c.get(2).asDouble() : null;
            recorrido.add(new Punto(c.get(1).asDouble(), c.get(0).asDouble(), altitud));
        }
        if (recorrido.isEmpty() || distanciaKm <= 0) {
            throw new ServicioExternoExcepcion(NO_DISPONIBLE);
        }

        double subida = 0;
        double bajada = 0;
        double acumuladaKm = 0;
        List<PuntoElevacion> perfil = new ArrayList<>();
        int paso = Math.max(1, recorrido.size() / PUNTOS_PERFIL);
        for (int i = 0; i < recorrido.size(); i++) {
            Punto p = recorrido.get(i);
            if (i > 0) {
                Punto previo = recorrido.get(i - 1);
                acumuladaKm += distanciaKm(previo, p);
                double diferencia = altura(p) - altura(previo);
                if (diferencia > 0) {
                    subida += diferencia;
                } else {
                    bajada -= diferencia;
                }
            }
            if (p.elevacion() != null && (i == 0 || i == recorrido.size() - 1 || i % paso == 0)) {
                perfil.add(new PuntoElevacion(Math.round(acumuladaKm * 100) / 100.0,
                        Math.round(p.elevacion() * 10) / 10.0, p.latitud(), p.longitud()));
            }
        }
        double ganada = propiedades.path("ascent").asDouble(resumen.path("ascent").asDouble(subida));
        double perdida = propiedades.path("descent").asDouble(resumen.path("descent").asDouble(bajada));
        return new Ruta(recorrido, distanciaKm, duracionMin, ganada, perdida, perfil);
    }

    private static double altura(Punto p) {
        return p.elevacion() == null ? 0 : p.elevacion();
    }

    private static double distanciaKm(Punto a, Punto b) {
        double dLat = Math.toRadians(b.latitud() - a.latitud());
        double dLng = Math.toRadians(b.longitud() - a.longitud());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.latitud())) * Math.cos(Math.toRadians(b.latitud()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
    }
}
