package pe.edu.untels.bicisafe.usuarios.evento;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRecibidoRepository extends JpaRepository<EventoRecibido, UUID> {
}
