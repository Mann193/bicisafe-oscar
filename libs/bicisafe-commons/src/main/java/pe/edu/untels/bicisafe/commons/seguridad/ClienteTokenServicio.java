package pe.edu.untels.bicisafe.commons.seguridad;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.untels.bicisafe.commons.correlacion.PropagadorCorrelacion;
import pe.edu.untels.bicisafe.commons.error.ServicioExternoExcepcion;

/**
 * Obtiene de ms-usuarios un token de servicio (JWT con rol SERVICIO) y lo reutiliza hasta
 * un minuto antes de que venza. Lo usan los servicios que llaman a otro servicio (AD-05).
 */
public class ClienteTokenServicio {

    private static final Duration MARGEN = Duration.ofMinutes(1);

    private final PropiedadesServicio propiedades;
    private final RestClient cliente;
    private String token;
    private Instant vence = Instant.EPOCH;

    /** Para subclases que emiten el token localmente (ms-usuarios). */
    protected ClienteTokenServicio() {
        this.propiedades = null;
        this.cliente = null;
    }

    public ClienteTokenServicio(PropiedadesServicio propiedades, RestClient.Builder constructor) {
        this.propiedades = propiedades;
        this.cliente = constructor.clone()
                .baseUrl(propiedades.usuariosUrl())
                .requestInterceptor(new PropagadorCorrelacion())
                .build();
    }

    /** Token vigente; lo renueva si está por vencer. */
    public synchronized String obtener() {
        if (token != null && Instant.now().isBefore(vence.minus(MARGEN))) {
            return token;
        }
        try {
            RespuestaToken respuesta = cliente.post()
                    .uri("/api/v1/auth/token-servicio")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("servicio", propiedades.nombre(), "secreto", propiedades.secreto()))
                    .retrieve()
                    .body(RespuestaToken.class);
            if (respuesta == null || respuesta.token() == null) {
                throw new ServicioExternoExcepcion("ms-usuarios no entregó un token de servicio.");
            }
            token = respuesta.token();
            vence = Instant.now().plusSeconds(respuesta.expiraEnSegundos());
            return token;
        } catch (RestClientException e) {
            throw new ServicioExternoExcepcion("No se pudo obtener el token de servicio: " + e.getMessage());
        }
    }

    /** Descarta el token en caché (por ejemplo, si el receptor respondió 401). */
    public synchronized void invalidar() {
        token = null;
        vence = Instant.EPOCH;
    }

    record RespuestaToken(String token, long expiraEnSegundos) {
    }
}
