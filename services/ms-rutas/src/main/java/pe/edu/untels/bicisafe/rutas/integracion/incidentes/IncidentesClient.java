package pe.edu.untels.bicisafe.rutas.integracion.incidentes;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import pe.edu.untels.bicisafe.commons.seguridad.InterceptorTokenServicio;
import pe.edu.untels.bicisafe.rutas.dto.IncidenteCercano;
import pe.edu.untels.bicisafe.rutas.service.ProveedorIncidentes;

/**
 * Cliente REST de ms-incidentes (única dependencia síncrona entre servicios, AD-04).
 * Usa token de servicio, tiempo de espera y circuit breaker de Resilience4j: si
 * ms-incidentes falla o está despertando, la ruta se entrega sin incidentes.
 */
@Component
public class IncidentesClient implements ProveedorIncidentes {

    private static final Logger LOGGER = LoggerFactory.getLogger(IncidentesClient.class);
    private static final ParameterizedTypeReference<List<IncidenteCercano>> LISTA = new ParameterizedTypeReference<>() { };

    private final RestClient cliente;
    private final CircuitBreaker circuitBreaker;

    @org.springframework.beans.factory.annotation.Autowired
    public IncidentesClient(RestClient.Builder constructor, ClienteTokenServicio clienteToken,
                            CircuitBreakerFactory<?, ?> fabricaCircuitos,
                            @Value("${bicisafe.incidentes.url:http://localhost:8083}") String urlBase,
                            @Value("${bicisafe.incidentes.tiempo-espera-ms:3000}") long tiempoEsperaMs) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(tiempoEsperaMs)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofMillis(tiempoEsperaMs));
        this.cliente = constructor.clone()
                .baseUrl(urlBase)
                .requestFactory(fabrica)
                .requestInterceptor(new InterceptorTokenServicio(clienteToken))
                .build();
        this.circuitBreaker = fabricaCircuitos.create("incidentes");
    }

    /** Para pruebas: recibe el cliente ya configurado (URL base e interceptor del token). */
    public IncidentesClient(RestClient cliente, CircuitBreakerFactory<?, ?> fabricaCircuitos) {
        this.cliente = cliente;
        this.circuitBreaker = fabricaCircuitos.create("incidentes");
    }

    @Override
    public ResultadoIncidentes cercanos(String polilinea, double radioMetros) {
        return circuitBreaker.run(() -> {
            List<IncidenteCercano> lista = cliente.get()
                    .uri(uri -> uri.path("/api/v1/incidentes/cercanos")
                            .queryParam("ruta", "{ruta}")
                            .queryParam("radio", radioMetros)
                            .build(polilinea))
                    .retrieve()
                    .body(LISTA);
            return new ResultadoIncidentes(lista == null ? List.of() : lista, true);
        }, error -> {
            LOGGER.warn("ms-incidentes no disponible, la ruta sale sin incidentes: {}", error.toString());
            return ResultadoIncidentes.noDisponible();
        });
    }
}
