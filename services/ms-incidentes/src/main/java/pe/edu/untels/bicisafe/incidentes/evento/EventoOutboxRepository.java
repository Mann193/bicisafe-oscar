package pe.edu.untels.bicisafe.incidentes.evento;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoOutboxRepository extends JpaRepository<EventoOutbox, UUID> {

    List<EventoOutbox> findByEstadoAndProximoIntentoLessThanEqualOrderByFechaCreacion(
            EventoOutbox.Estado estado, Instant ahora, Pageable pagina);
}
