package pe.edu.untels.bicisafe.rutas.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import pe.edu.untels.bicisafe.rutas.integracion.incidentes.IncidentesClient;

/** Circuit breaker hacia ms-incidentes (Tabla 7): si falla, la ruta sale sin incidentes. */
class IncidentesClientTest {

    private MockRestServiceServer servidor;
    private IncidentesClient cliente;

    @BeforeEach
    void preparar() {
        RestClient.Builder constructor = RestClient.builder().baseUrl("http://incidentes");
        servidor = MockRestServiceServer.bindTo(constructor).build();
        ClienteTokenServicio token = mock(ClienteTokenServicio.class);
        when(token.obtener()).thenReturn("tok-servicio");
        var fabrica = new Resilience4JCircuitBreakerFactory(CircuitBreakerRegistry.ofDefaults(),
                TimeLimiterRegistry.ofDefaults(), null, new Resilience4JConfigurationProperties());
        constructor.requestInterceptor(new pe.edu.untels.bicisafe.commons.seguridad.InterceptorTokenServicio(token));
        cliente = new IncidentesClient(constructor.build(), fabrica);
    }

    @Test
    void consultaConTokenDeServicioYPolilinea() {
        servidor.expect(requestTo(Matchers.startsWith("http://incidentes/api/v1/incidentes/cercanos")))
                .andExpect(header("Authorization", "Bearer tok-servicio"))
                .andExpect(queryParam("radio", "150.0"))
                .andRespond(withSuccess("[{\"titulo\":\"Bache\",\"latitud\":-12.0,\"longitud\":-77.0,\"estado\":\"PENDIENTE\","
                        + "\"categoria\":{\"codigo\":\"BACHE\",\"nombre\":\"Bache\"}}]", MediaType.APPLICATION_JSON));

        var resultado = cliente.cercanos("_p~iF~ps|U", 150);

        assertThat(resultado.disponible()).isTrue();
        assertThat(resultado.incidentes()).hasSize(1);
        assertThat(resultado.incidentes().get(0).categoria().nombre()).isEqualTo("Bache");
    }

    @Test
    void siMsIncidentesFallaDevuelveNoDisponible() {
        servidor.expect(requestTo(Matchers.startsWith("http://incidentes/"))).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        var resultado = cliente.cercanos("abc", 150);
        assertThat(resultado.disponible()).isFalse();
        assertThat(resultado.incidentes()).isEmpty();
    }
}
