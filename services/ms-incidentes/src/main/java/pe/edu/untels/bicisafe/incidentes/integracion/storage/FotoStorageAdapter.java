package pe.edu.untels.bicisafe.incidentes.integracion.storage;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.untels.bicisafe.commons.error.ServicioExternoExcepcion;
import pe.edu.untels.bicisafe.incidentes.service.AlmacenFotos;

/**
 * Sube las fotos a Supabase Storage y genera URL firmadas (AD-12). La clave de servicio
 * de Supabase solo vive en las variables de entorno de ms-incidentes.
 */
public class FotoStorageAdapter implements AlmacenFotos {

    private static final int VIGENCIA_URL_SEGUNDOS = 3600;

    private final RestClient cliente;
    private final String urlBase;
    private final String bucket;
    private final Map<String, UrlFirmada> cache = new ConcurrentHashMap<>();

    public FotoStorageAdapter(RestClient.Builder constructor, String urlBase, String claveServicio, String bucket) {
        this.urlBase = urlBase.replaceAll("/$", "");
        this.bucket = bucket;
        this.cliente = constructor.clone()
                .baseUrl(this.urlBase + "/storage/v1")
                .defaultHeader("Authorization", "Bearer " + claveServicio)
                .defaultHeader("apikey", claveServicio)
                .build();
    }

    @Override
    public String guardar(String nombre, byte[] jpeg) {
        String ruta = "incidentes/" + nombre;
        try {
            cliente.post()
                    .uri("/object/{bucket}/{ruta}", bucket, ruta)
                    .contentType(MediaType.IMAGE_JPEG)
                    .body(jpeg)
                    .retrieve()
                    .toBodilessEntity();
            return ruta;
        } catch (RestClientException e) {
            throw new ServicioExternoExcepcion("No se pudo guardar la foto. Intenta de nuevo o repórtalo sin foto.");
        }
    }

    @Override
    public String url(String ruta) {
        UrlFirmada enCache = cache.get(ruta);
        if (enCache != null && Instant.now().isBefore(enCache.vence())) {
            return enCache.url();
        }
        try {
            RespuestaFirma respuesta = cliente.post()
                    .uri("/object/sign/{bucket}/{ruta}", bucket, ruta)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("expiresIn", VIGENCIA_URL_SEGUNDOS))
                    .retrieve()
                    .body(RespuestaFirma.class);
            if (respuesta == null || respuesta.signedURL() == null) {
                return null;
            }
            String url = urlBase + "/storage/v1" + respuesta.signedURL();
            cache.put(ruta, new UrlFirmada(url, Instant.now().plusSeconds(VIGENCIA_URL_SEGUNDOS - 300)));
            return url;
        } catch (RestClientException e) {
            return null;
        }
    }

    @Override
    public byte[] leer(String ruta) {
        throw new UnsupportedOperationException("Las fotos de Supabase se sirven con URL firmadas.");
    }

    record RespuestaFirma(String signedURL) {
    }

    private record UrlFirmada(String url, Instant vence) {
    }
}
