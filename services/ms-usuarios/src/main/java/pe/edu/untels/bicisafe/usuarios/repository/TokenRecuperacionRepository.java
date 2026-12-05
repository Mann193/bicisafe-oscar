package pe.edu.untels.bicisafe.usuarios.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRecuperacion;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, UUID> {

    Optional<TokenRecuperacion> findByToken(String token);

    @Modifying
    @Query("delete from TokenRecuperacion t where t.usuario.id = :usuarioId")
    void eliminarDeUsuario(UUID usuarioId);
}
