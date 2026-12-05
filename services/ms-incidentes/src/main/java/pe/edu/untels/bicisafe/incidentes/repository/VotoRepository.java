package pe.edu.untels.bicisafe.incidentes.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.incidentes.domain.Voto;

public interface VotoRepository extends JpaRepository<Voto, UUID> {

    boolean existsByIncidenteIdAndUsuarioId(UUID incidenteId, UUID usuarioId);

    List<Voto> findByUsuarioIdAndIncidenteIdIn(UUID usuarioId, Collection<UUID> incidentes);
}
