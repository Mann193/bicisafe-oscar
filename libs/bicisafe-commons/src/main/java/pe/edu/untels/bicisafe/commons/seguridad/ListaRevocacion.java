package pe.edu.untels.bicisafe.commons.seguridad;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Identificadores (jti) de los JWT cerrados con «Cerrar sesión» (HU-02). Se descargan de
 * ms-usuarios cada 30 s; si ms-usuarios no responde se conserva la última lista conocida.
 * La usan el gateway y cada servicio al validar el token.
 */
public class ListaRevocacion implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(ListaRevocacion.class);

    private final URI origen;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json = JsonMapper.builder().build();
    private final ScheduledExecutorService tarea;
    private volatile Set<String> revocados = Set.of();

    public ListaRevocacion(String uri, Duration intervalo) {
        this.origen = URI.create(uri);
        this.tarea = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread hilo = new Thread(r, "lista-revocacion");
            hilo.setDaemon(true);
            return hilo;
        });
        tarea.scheduleWithFixedDelay(this::actualizar, 0, intervalo.toMillis(), TimeUnit.MILLISECONDS);
    }

    public boolean estaRevocado(String jti) {
        return jti != null && revocados.contains(jti);
    }

    /** Descarga la lista; público para poder forzarlo en pruebas. */
    public void actualizar() {
        try {
            HttpResponse<String> respuesta = http.send(
                    HttpRequest.newBuilder(origen).timeout(Duration.ofSeconds(10)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() != 200) {
                return;
            }
            Set<String> nuevos = new HashSet<>();
            for (JsonNode nodo : json.readTree(respuesta.body())) {
                nuevos.add(nodo.path("jti").asString());
            }
            revocados = Set.copyOf(nuevos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.debug("No se pudo actualizar la lista de tokens revocados: {}", e.getMessage());
        }
    }

    @Override
    public void close() {
        tarea.shutdownNow();
    }
}
