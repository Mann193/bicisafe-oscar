package pe.edu.untels.bicisafe.gateway.filtro;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Límite de peticiones por IP en ventanas de un minuto (control de carga, NIST SP 800-204).
 * El cálculo de rutas tiene un límite menor para cuidar la cuota de OpenRouteService.
 * Se guarda en memoria porque hay una sola instancia del gateway (sin Redis, R1).
 */
@Component
public class LimitadorPeticiones implements WebFilter {

    private final int limiteGeneral;
    private final int limiteRutas;
    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();

    public LimitadorPeticiones(@Value("${bicisafe.limite.general-por-minuto:120}") int limiteGeneral,
                               @Value("${bicisafe.limite.rutas-por-minuto:20}") int limiteRutas) {
        this.limiteGeneral = limiteGeneral;
        this.limiteRutas = limiteRutas;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain cadena) {
        ServerHttpRequest peticion = exchange.getRequest();
        String ruta = peticion.getPath().value();
        if (!ruta.startsWith("/api/")) {
            return cadena.filter(exchange);
        }
        boolean esCalculoRuta = "/api/v1/rutas".equals(ruta);
        String clave = ip(peticion) + (esCalculoRuta ? "|rutas" : "|general");
        int limite = esCalculoRuta ? limiteRutas : limiteGeneral;
        long minuto = Instant.now().getEpochSecond() / 60;
        Ventana ventana = ventanas.compute(clave, (k, v) -> v == null || v.minuto != minuto ? new Ventana(minuto) : v);
        if (ventana.contador.incrementAndGet() > limite) {
            exchange.getResponse().getHeaders().set("Retry-After", "60");
            return pe.edu.untels.bicisafe.gateway.config.Respuestas.error(exchange, HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiadas peticiones. Espera un minuto e intenta de nuevo.");
        }
        return cadena.filter(exchange);
    }

    /** Limpia las ventanas viejas para no acumular memoria. */
    @Scheduled(fixedRate = 120_000)
    public void limpiar() {
        long minuto = Instant.now().getEpochSecond() / 60;
        ventanas.entrySet().removeIf(e -> e.getValue().minuto < minuto - 1);
    }

    static String ip(ServerHttpRequest peticion) {
        String reenviada = peticion.getHeaders().getFirst("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            return reenviada.split(",")[0].trim();
        }
        return peticion.getRemoteAddress() == null ? "desconocida" : peticion.getRemoteAddress().getAddress().getHostAddress();
    }

    private static final class Ventana {
        private final long minuto;
        private final AtomicInteger contador = new AtomicInteger();

        private Ventana(long minuto) {
            this.minuto = minuto;
        }
    }
}
