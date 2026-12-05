package pe.edu.untels.bicisafe.incidentes.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.incidentes.domain.ReporteAbuso;

public interface ReporteAbusoRepository extends JpaRepository<ReporteAbuso, UUID> {

    boolean existsByIncidenteIdAndUsuarioId(UUID incidenteId, UUID usuarioId);

    @Query("select r.incidenteId from ReporteAbuso r where r.usuarioId = :usuarioId and r.incidenteId in :incidentes")
    List<UUID> incidentesReportadosPor(UUID usuarioId, Collection<UUID> incidentes);
}
