package pe.edu.untels.bicisafe.alertas.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.alertas.domain.Destinatario;

public interface DestinatarioRepository extends JpaRepository<Destinatario, UUID> {
}
