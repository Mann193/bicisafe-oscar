package pe.edu.untels.bicisafe.incidentes.evento;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Entrega los eventos de la outbox por HTTPS con un token de servicio (Tabla 14). Intenta
 * enseguida tras el commit y, si el receptor no responde (por ejemplo, porque está
 * despertando en Render), reintenta con espera creciente.
 */
@Component
public class PublicadorEventos {

    private static final Logger LOGGER = LoggerFactory.getLogger(PublicadorEventos.class);
    private static final TypeReference<Map<String, Object>> TIPO_MAPA = new TypeReference<>() { };

    private final EventoOutboxRepository repositorio;
    private final DestinosEventos destinos;
    private final ClienteTokenServicio clienteToken;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaccion;
    private final RestClient cliente;
    private final String emisor;

    public PublicadorEventos(EventoOutboxRepository repositorio, DestinosEventos destinos,
                             ClienteTokenServicio clienteToken, ObjectMapper objectMapper,
                             TransactionTemplate transaccion, RestClient.Builder constructor,
                             @Value("${spring.application.name}") String emisor) {
        this.repositorio = repositorio;
        this.destinos = destinos;
        this.clienteToken = clienteToken;
        this.objectMapper = objectMapper;
        this.transaccion = transaccion;
        this.cliente = constructor.build();
        this.emisor = emisor;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alRegistrarEvento(RegistroEventos.EventoRegistrado aviso) {
        publicarPendientes();
    }

    @Scheduled(fixedDelayString = "${bicisafe.eventos.intervalo-ms:5000}", initialDelay = 5000)
    public synchronized void publicarPendientes() {
        List<EventoOutbox> pendientes = repositorio.findByEstadoAndProximoIntentoLessThanEqualOrderByFechaCreacion(
                EventoOutbox.Estado.PENDIENTE, Instant.now(), PageRequest.of(0, 20));
        for (EventoOutbox evento : pendientes) {
            entregar(evento);
        }
    }

    void entregar(EventoOutbox evento) {
        String error = null;
        try {
            String url = destinos.urlDe(evento.getDestino());
            EventoDominio sobre = new EventoDominio(evento.getId(), evento.getTipo(), emisor,
                    evento.getFechaCreacion(), objectMapper.readValue(evento.getDatos(), TIPO_MAPA));
            cliente.post()
                    .uri(url + EventoDominio.RUTA_RECEPCION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + clienteToken.obtener())
                    .body(sobre)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            error = e.getMessage();
            LOGGER.warn("No se pudo entregar el evento {} {} a {}: {}", evento.getTipo(), evento.getId(),
                    evento.getDestino(), error);
        }
        String errorFinal = error;
        transaccion.executeWithoutResult(estado -> repositorio.findById(evento.getId()).ifPresent(e -> {
            if (e.getEstado() != EventoOutbox.Estado.PENDIENTE) {
                return;
            }
            if (errorFinal == null) {
                e.marcarEnviado(Instant.now());
            } else {
                e.registrarFallo(errorFinal, Instant.now());
            }
            repositorio.save(e);
        }));
    }

    /** URL base de cada servicio receptor (AD-06: URL fijas en variables de entorno). */
    @Component
    @ConfigurationProperties(prefix = "bicisafe.eventos")
    public static class DestinosEventos {

        private Map<String, String> destinos = Map.of();

        public Map<String, String> getDestinos() {
            return destinos;
        }

        public void setDestinos(Map<String, String> destinos) {
            this.destinos = destinos;
        }

        public String urlDe(String destino) {
            String url = destinos.get(destino);
            if (url == null || url.isBlank()) {
                throw new IllegalStateException("No hay URL configurada para el destino " + destino);
            }
            return url;
        }
    }
}
