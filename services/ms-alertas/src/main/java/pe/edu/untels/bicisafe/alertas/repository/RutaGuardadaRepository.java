package pe.edu.untels.bicisafe.alertas.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.alertas.domain.RutaGuardada;

public interface RutaGuardadaRepository extends JpaRepository<RutaGuardada, UUID> {

    List<RutaGuardada> findByUsuarioIdOrderByFechaCreacionDesc(UUID usuarioId);

    long countByUsuarioId(UUID usuarioId);

    /** Rutas con alertas activas a {@code radio} metros o menos del incidente (ST_DWithin, HU-17). */
    @Query(value = """
            SELECT r.* FROM ruta_guardada r
            WHERE r.alertas_activas
              AND ST_DWithin(r.trazado::geography,
                             ST_SetSRID(ST_MakePoint(:longitud, :latitud), 4326)::geography, :radio)
            """, nativeQuery = true)
    List<RutaGuardada> buscarAfectadas(double latitud, double longitud, double radio);

    @Modifying
    @Query("delete from RutaGuardada r where r.usuarioId = :usuarioId")
    int eliminarDeUsuario(UUID usuarioId);
}
