package pe.edu.untels.bicisafe.incidentes.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.incidentes.domain.CambioParametro;

public interface CambioParametroRepository extends JpaRepository<CambioParametro, UUID> {

    List<CambioParametro> findTop50ByOrderByFechaDesc();
}
