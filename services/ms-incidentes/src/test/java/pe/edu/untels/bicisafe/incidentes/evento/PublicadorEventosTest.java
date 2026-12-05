package pe.edu.untels.bicisafe.incidentes.evento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import tools.jackson.databind.json.JsonMapper;

/** Entrega de la outbox (AD-04): token de servicio, 202 marca enviado y un fallo reprograma el intento. */
class PublicadorEventosTest {

    private EventoOutboxRepository repositorio;
    private MockRestServiceServer servidor;
    private PublicadorEventos publicador;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparar() {
        repositorio = mock(EventoOutboxRepository.class);
        ClienteTokenServicio token = mock(ClienteTokenServicio.class);
        when(token.obtener()).thenReturn("token-servicio");
        TransactionTemplate transaccion = mock(TransactionTemplate.class);
        doAnswer(inv -> {
            ((Consumer<TransactionStatus>) inv.getArgument(0)).accept(null);
            return null;
        }).when(transaccion).executeWithoutResult(any());
        RestClient.Builder constructor = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(constructor).build();
        PublicadorEventos.DestinosEventos destinos = new PublicadorEventos.DestinosEventos();
        destinos.setDestinos(Map.of("ms-alertas", "http://alertas"));
        publicador = new PublicadorEventos(repositorio, destinos, token, JsonMapper.builder().build(), transaccion,
                constructor, "ms-incidentes");
    }

    @Test
    void entregaConTokenDeServicioYMarcaEnviado() {
        EventoOutbox evento = new EventoOutbox("IncidenteConfirmado", "ms-alertas", "{\"latitud\":-12.1}", Instant.now());
        when(repositorio.findByEstadoAndProximoIntentoLessThanEqualOrderByFechaCreacion(any(), any(), any()))
                .thenReturn(List.of(evento));
        when(repositorio.findById(evento.getId())).thenReturn(Optional.of(evento));
        servidor.expect(requestTo("http://alertas/eventos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-servicio"))
                .andExpect(jsonPath("$.tipo").value("IncidenteConfirmado"))
                .andExpect(jsonPath("$.emisor").value("ms-incidentes"))
                .andExpect(jsonPath("$.datos.latitud").value(-12.1))
                .andRespond(withStatus(HttpStatus.ACCEPTED));

        publicador.publicarPendientes();

        servidor.verify();
        assertThat(evento.getEstado()).isEqualTo(EventoOutbox.Estado.ENVIADO);
    }

    @Test
    void siElReceptorNoRespondeReintentaConEsperaCreciente() {
        EventoOutbox evento = new EventoOutbox("IncidenteConfirmado", "ms-alertas", "{}", Instant.now());
        when(repositorio.findById(evento.getId())).thenReturn(Optional.of(evento));
        servidor.expect(requestTo("http://alertas/eventos")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        Instant antes = Instant.now();
        publicador.entregar(evento);

        assertThat(evento.getEstado()).isEqualTo(EventoOutbox.Estado.PENDIENTE);
        assertThat(evento.getIntentos()).isEqualTo(1);
        assertThat(evento.getProximoIntento()).isAfter(antes);
    }

    @Test
    void trasMuchosFallosQuedaFallido() {
        EventoOutbox evento = new EventoOutbox("X", "ms-alertas", "{}", Instant.now());
        for (int i = 0; i < EventoOutbox.MAXIMO_INTENTOS; i++) {
            evento.registrarFallo("caído", Instant.now());
        }
        assertThat(evento.getEstado()).isEqualTo(EventoOutbox.Estado.FALLIDO);
    }
}
