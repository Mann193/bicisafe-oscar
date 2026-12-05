package pe.edu.untels.bicisafe.gateway.filtro;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import reactor.core.publisher.Mono;

/** Crea el ID de correlación de cada petición y lo reenvía al microservicio de destino. */
@Component
public class FiltroCorrelacion implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain cadena) {
        String id = CorrelacionId.normalizar(exchange.getRequest().getHeaders().getFirst(CorrelacionId.ENCABEZADO));
        ServerWebExchange conId = exchange.mutate()
                .request(r -> r.headers(h -> h.set(CorrelacionId.ENCABEZADO, id)))
                .build();
        conId.getResponse().getHeaders().set(CorrelacionId.ENCABEZADO, id);
        return cadena.filter(conId);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
