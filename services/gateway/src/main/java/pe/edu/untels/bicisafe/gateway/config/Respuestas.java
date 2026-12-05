package pe.edu.untels.bicisafe.gateway.config;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** Respuestas de error del gateway en el formato común de los servicios. */
public final class Respuestas {

    private Respuestas() {
    }

    public static Mono<Void> error(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        return ConfiguracionSeguridad.escribir(exchange, estado, mensaje);
    }
}
