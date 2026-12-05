package pe.edu.untels.bicisafe.alertas.evento;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pe.edu.untels.bicisafe.alertas.service.AlertaService;
import pe.edu.untels.bicisafe.alertas.service.DestinatarioService;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;

/** Receptor idempotente de ms-alertas (AD-04, Tabla 14). */
class ProcesadorEventosTest {

    private final EventoRecibidoRepository recibidos = mock(EventoRecibidoRepository.class);
    private final DestinatarioService destinatarios = mock(DestinatarioService.class);
    private final AlertaService alertas = mock(AlertaService.class);
    private final ProcesadorEventos procesador = new ProcesadorEventos(recibidos, destinatarios, alertas);

    @Test
    void incidenteConfirmadoDisparaLasAlertas() {
        UUID incidente = UUID.randomUUID();
        procesador.procesar(new EventoDominio(UUID.randomUUID(), "IncidenteConfirmado", "ms-incidentes", Instant.now(),
                Map.of("incidenteId", incidente.toString(), "categoria", "Bache", "ubicacion", "Av. Arequipa",
                        "descripcion", "Hueco", "latitud", -12.09, "longitud", -77.03)));
        verify(alertas).notificarIncidenteConfirmado(incidente, "Bache", "Av. Arequipa", "Hueco", -12.09, -77.03);
        verify(recibidos).save(any(EventoRecibido.class));
    }

    @Test
    void usuarioRegistradoYCuentaEliminada() {
        UUID usuario = UUID.randomUUID();
        procesador.procesar(new EventoDominio(UUID.randomUUID(), "UsuarioRegistrado", "ms-usuarios", Instant.now(),
                Map.of("usuarioId", usuario.toString(), "correo", "a@b.pe", "nombre", "A", "enlace", "http://x")));
        verify(destinatarios).usuarioRegistrado(usuario, "a@b.pe", "A", "http://x");
        procesador.procesar(new EventoDominio(UUID.randomUUID(), "RecuperacionSolicitada", "ms-usuarios", Instant.now(),
                Map.of("usuarioId", usuario.toString(), "correo", "a@b.pe", "nombre", "A", "enlace", "http://y")));
        verify(destinatarios).recuperacionSolicitada(usuario, "a@b.pe", "A", "http://y");
        procesador.procesar(new EventoDominio(UUID.randomUUID(), "CuentaEliminada", "ms-usuarios", Instant.now(),
                Map.of("usuarioId", usuario.toString())));
        verify(destinatarios).cuentaEliminada(usuario);
    }

    @Test
    void unEventoRepetidoNoEnviaDosCorreos() {
        UUID id = UUID.randomUUID();
        when(recibidos.existsById(id)).thenReturn(true);
        procesador.procesar(new EventoDominio(id, "IncidenteConfirmado", "ms-incidentes", Instant.now(), Map.of()));
        verify(alertas, never()).notificarIncidenteConfirmado(any(), any(), any(), any(), anyDouble(), anyDouble());
    }
}
