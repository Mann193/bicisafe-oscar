package pe.edu.untels.bicisafe.incidentes.evento;

import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Guarda un evento en la outbox. Debe llamarse dentro de la transacción del cambio de
 * negocio, para que ambos se confirmen o se descarten juntos.
 */
@Component
public class RegistroEventos {

    private final EventoOutboxRepository repositorio;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher publicadorLocal;

    public RegistroEventos(EventoOutboxRepository repositorio, ObjectMapper objectMapper,
                           ApplicationEventPublisher publicadorLocal) {
        this.repositorio = repositorio;
        this.objectMapper = objectMapper;
        this.publicadorLocal = publicadorLocal;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String tipo, String destino, Map<String, Object> datos) {
        EventoOutbox evento = new EventoOutbox(tipo, destino, objectMapper.writeValueAsString(datos), Instant.now());
        repositorio.save(evento);
        // Aviso local: tras el commit se intenta la entrega inmediata (ver PublicadorEventos).
        publicadorLocal.publishEvent(new EventoRegistrado(evento.getId()));
    }

    /** Señal interna (en memoria) de que hay un evento nuevo en la outbox. */
    public record EventoRegistrado(java.util.UUID id) {
    }
}
