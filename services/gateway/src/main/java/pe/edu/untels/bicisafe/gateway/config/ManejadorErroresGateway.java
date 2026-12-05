package pe.edu.untels.bicisafe.gateway.config;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Si un microservicio no responde (por ejemplo, porque Render lo está despertando), el
 * gateway contesta 503 con un mensaje claro en lugar de un error genérico.
 */
@Component
@Order(-2)
public class ManejadorErroresGateway implements ErrorWebExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ManejadorErroresGateway.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(error);
        }
        if (esCaida(error)) {
            LOGGER.warn("Servicio no disponible para {}: {}", exchange.getRequest().getPath(), error.toString());
            return Respuestas.error(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio no está disponible en este momento (puede estar iniciando). Intenta en un minuto.");
        }
        if (error instanceof ResponseStatusException rse) {
            HttpStatus estado = HttpStatus.resolve(rse.getStatusCode().value());
            if (estado != null && estado.is4xxClientError()) {
                return Respuestas.error(exchange, estado,
                        estado == HttpStatus.NOT_FOUND ? "Recurso no encontrado." : "La petición no es válida.");
            }
        }
        LOGGER.error("Error en el gateway", error);
        return Respuestas.error(exchange, HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno. Intenta de nuevo.");
    }

    private static boolean esCaida(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof ConnectException || t instanceof TimeoutException
                    || t.getClass().getSimpleName().contains("Timeout")) {
                return true;
            }
        }
        return false;
    }
}
