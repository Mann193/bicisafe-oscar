package pe.edu.untels.bicisafe.usuarios.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;
import pe.edu.untels.bicisafe.usuarios.evento.EventoRecibido;
import pe.edu.untels.bicisafe.usuarios.evento.EventoRecibidoRepository;
import pe.edu.untels.bicisafe.usuarios.evento.ProcesadorEventos;
import pe.edu.untels.bicisafe.usuarios.service.ReputacionService;

/** El receptor de eventos aplica cada evento una sola vez (AD-04). */
class ProcesadorEventosTest {

    private final EventoRecibidoRepository recibidos = mock(EventoRecibidoRepository.class);
    private final ReputacionService reputacion = mock(ReputacionService.class);
    private final ProcesadorEventos procesador = new ProcesadorEventos(recibidos, reputacion);

    @Test
    void aplicaReporteOcultadoYGuardaElIdentificador() {
        UUID autor = UUID.randomUUID();
        EventoDominio evento = new EventoDominio(UUID.randomUUID(), "ReporteOcultado", "ms-incidentes", Instant.now(),
                Map.of("autorId", autor.toString()));
        procesador.procesar(evento);
        verify(reputacion).penalizarReporteOcultado(autor);
        verify(recibidos).save(any(EventoRecibido.class));
    }

    @Test
    void premiaConLosPuntosDelEvento() {
        UUID autor = UUID.randomUUID();
        procesador.procesar(new EventoDominio(UUID.randomUUID(), "IncidenteConfirmadoPorComunidad", "ms-incidentes",
                Instant.now(), Map.of("autorId", autor.toString(), "puntos", 3)));
        verify(reputacion).premiarReporteConfirmado(autor, 3);
    }

    @Test
    void ignoraDuplicados() {
        UUID id = UUID.randomUUID();
        when(recibidos.existsById(id)).thenReturn(true);
        procesador.procesar(new EventoDominio(id, "ReporteOcultado", "ms-incidentes", Instant.now(),
                Map.of("autorId", UUID.randomUUID().toString())));
        verify(reputacion, never()).penalizarReporteOcultado(any());
    }

    @Test
    void rechazaEventoSinIdentificador() {
        assertThatThrownBy(() -> procesador.procesar(new EventoDominio(null, "X", "y", Instant.now(), Map.of())))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }
}
