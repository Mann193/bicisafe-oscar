package pe.edu.untels.bicisafe.incidentes.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.incidentes.domain.Parametro;

public interface ParametroRepository extends JpaRepository<Parametro, String> {

    List<Parametro> findAllByOrderByClave();
}
