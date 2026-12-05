package pe.edu.untels.bicisafe.incidentes.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, UUID> {

    List<Categoria> findByActivaTrueOrderByNombre();

    List<Categoria> findAllByOrderByNombre();

    Optional<Categoria> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);
}
