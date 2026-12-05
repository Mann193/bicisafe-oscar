package pe.edu.untels.bicisafe.alertas.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.alertas.domain.AlertaEnviada;

public interface AlertaEnviadaRepository extends JpaRepository<AlertaEnviada, UUID> {

    boolean existsByIncidenteIdAndRutaId(UUID incidenteId, UUID rutaId);
}
