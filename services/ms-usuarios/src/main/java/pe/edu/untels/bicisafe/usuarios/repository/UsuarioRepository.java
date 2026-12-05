package pe.edu.untels.bicisafe.usuarios.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.usuarios.domain.EstadoUsuario;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByEstado(EstadoUsuario estado);

    @Query("select coalesce(avg(u.reputacion), 0) from Usuario u where u.estado = :estado")
    double promedioReputacion(EstadoUsuario estado);

    @Query("select u.reputacion from Usuario u where u.estado = :estado")
    List<Integer> reputaciones(EstadoUsuario estado);

    @Query("select u.fechaRegistro from Usuario u")
    List<java.time.Instant> fechasRegistro();
}
