package pe.edu.untels.bicisafe.usuarios.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRevocado;

public interface TokenRevocadoRepository extends JpaRepository<TokenRevocado, String> {

    List<TokenRevocado> findByExpiraAfter(Instant ahora);

    @Modifying
    @Query("delete from TokenRevocado t where t.expira < :ahora")
    int eliminarVencidos(Instant ahora);
}
