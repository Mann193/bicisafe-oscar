package pe.edu.untels.bicisafe.rutas.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.commons.error.ServicioExternoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.rutas.domain.Punto;
import pe.edu.untels.bicisafe.rutas.integracion.ors.OrsAdapter;

/** Adaptador de OpenRouteService (AD-11) contra un servidor simulado. */
class OrsAdapterTest {

    private static final String RUTA = """
            {"features":[{"properties":{"summary":{"distance":2500,"duration":600},"ascent":12.5,"descent":3},
              "geometry":{"coordinates":[[-77.04,-12.08,100],[-77.035,-12.09,110],[-77.03,-12.10,112]]}}]}""";

    private MockRestServiceServer servidor;
    private OrsAdapter adaptador;

    @BeforeEach
    void preparar() {
        RestClient.Builder constructor = RestClient.builder().baseUrl("https://ors")
                .defaultHeader("Authorization", "clave-secreta");
        servidor = MockRestServiceServer.bindTo(constructor).ignoreExpectOrder(true).build();
        adaptador = new OrsAdapter(constructor.build());
    }

    @Test
    void calculaRutaCicloRegularConElevacion() {
        servidor.expect(requestTo("https://ors/v2/directions/cycling-regular/geojson"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "clave-secreta"))
                .andExpect(jsonPath("$.elevation").value(true))
                .andExpect(jsonPath("$.coordinates[0][0]").value(-77.04))
                .andRespond(withSuccess(RUTA, MediaType.APPLICATION_JSON));

        var ruta = adaptador.calcularRutaCiclista(Punto.de(-12.08, -77.04), Punto.de(-12.10, -77.03));

        assertThat(ruta.distanciaKm()).isEqualTo(2.5);
        assertThat(ruta.duracionMin()).isEqualTo(10);
        assertThat(ruta.elevacionGanadaMetros()).isEqualTo(12.5);
        assertThat(ruta.recorrido()).hasSize(3);
        assertThat(ruta.perfilElevacion()).hasSize(3);
        assertThat(ruta.perfilElevacion().get(2).latitud()).isEqualTo(-12.10);
    }

    @Test
    void traduceCuotaAgotadaYPuntosNoTransitables() {
        servidor.expect(requestTo("https://ors/v2/directions/cycling-regular/geojson"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertThatThrownBy(() -> adaptador.calcularRutaCiclista(Punto.de(-12.08, -77.04), Punto.de(-12.1, -77.03)))
                .isInstanceOf(ServicioExternoExcepcion.class).hasMessageContaining("límite");

        servidor.reset();
        servidor.expect(requestTo("https://ors/v2/directions/cycling-regular/geojson"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":2010,\"message\":\"Could not find routable point within a radius for coordinate 1\"}}"));
        assertThatThrownBy(() -> adaptador.calcularRutaCiclista(Punto.de(-12.08, -77.04), Punto.de(-12.1, -77.03)))
                .isInstanceOf(SolicitudInvalidaExcepcion.class).hasMessageContaining("destino");

        servidor.reset();
        servidor.expect(requestTo("https://ors/v2/directions/cycling-regular/geojson"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThatThrownBy(() -> adaptador.calcularRutaCiclista(Punto.de(-12.08, -77.04), Punto.de(-12.1, -77.03)))
                .isInstanceOf(ServicioExternoExcepcion.class);
    }

    @Test
    void geocodificaSoloDentroDeLima() {
        servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("https://ors/geocode/autocomplete")))
                .andExpect(queryParam("text", "kennedy"))
                .andExpect(queryParam("boundary.country", "PE"))
                .andRespond(withSuccess("""
                        {"features":[
                          {"geometry":{"coordinates":[-77.03,-12.12]},"properties":{"label":"Parque Kennedy, Miraflores","locality":"Miraflores"}},
                          {"geometry":{"coordinates":[-71.53,-16.40]},"properties":{"label":"Kennedy, Arequipa"}}]}""",
                        MediaType.APPLICATION_JSON));

        var lugares = adaptador.buscarLugares("kennedy", 6);

        assertThat(lugares).hasSize(1);
        assertThat(lugares.get(0).distrito()).isEqualTo("Miraflores");
    }

    @Test
    void geocodificacionInversaConRespaldoDeCoordenadas() {
        servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("https://ors/geocode/reverse")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        var lugar = adaptador.lugarEn(Punto.de(-12.1, -77.0));
        assertThat(lugar.nombre()).contains("-12.1");
        assertThat(lugar.distrito()).isNull();
    }
}
