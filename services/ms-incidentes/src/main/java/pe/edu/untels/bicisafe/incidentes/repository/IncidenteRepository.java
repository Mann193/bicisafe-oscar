package pe.edu.untels.bicisafe.incidentes.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.untels.bicisafe.incidentes.domain.EstadoIncidente;
import pe.edu.untels.bicisafe.incidentes.domain.Incidente;

/** Acceso a incidentes con consultas espaciales de PostGIS (AD-09, índice GiST sobre ubicacion). */
public interface IncidenteRepository extends JpaRepository<Incidente, UUID> {

    /** Incidentes vigentes del mapa (HU-10). La vigencia se filtra en cada consulta (AD-13). */
    List<Incidente> findByEstadoInAndFechaExpiracionAfterOrderByFechaCreacionDesc(
            Collection<EstadoIncidente> estados, Instant ahora);

    List<Incidente> findByAutorIdOrderByFechaCreacionDesc(UUID autorId);

    List<Incidente> findByEstadoInAndFechaExpiracionLessThanEqual(Collection<EstadoIncidente> estados, Instant ahora);

    long countByAutorIdAndFechaCreacionGreaterThanEqual(UUID autorId, Instant desde);

    /** Incidentes vigentes a {@code radio} metros o menos del trazado (HU-09). */
    @Query(value = """
            SELECT i.* FROM incidente i
            WHERE i.estado IN ('PENDIENTE', 'EN_DISPUTA', 'CONFIRMADO')
              AND i.fecha_expiracion > :ahora
              AND ST_DWithin(i.ubicacion::geography, ST_GeomFromText(:trazadoWkt, 4326)::geography, :radio)
            ORDER BY i.fecha_creacion DESC
            """, nativeQuery = true)
    List<Incidente> buscarCercanosATrazado(String trazadoWkt, double radio, Instant ahora);

    /**
     * ¿Hay un reporte de la misma categoría cerca que siga vigente o que se haya creado en
     * la ventana de duplicados (24 h)? Los resueltos e inválidos no cuentan (HU-11).
     */
    @Query(value = """
            SELECT count(*) > 0 FROM incidente i
            WHERE i.categoria_id = :categoriaId
              AND i.estado NOT IN ('RESUELTO', 'INVALIDO')
              AND (i.fecha_expiracion > :ahora OR i.fecha_creacion > :desde)
              AND ST_DWithin(i.ubicacion::geography,
                             ST_SetSRID(ST_MakePoint(:longitud, :latitud), 4326)::geography, :radio)
            """, nativeQuery = true)
    boolean existeDuplicado(UUID categoriaId, double latitud, double longitud, double radio, Instant ahora,
                            Instant desde);

    @Query("""
            select coalesce(i.distrito, 'Sin distrito') as clave, count(i) as total from Incidente i
            where i.fechaCreacion >= :desde and i.fechaCreacion < :hasta
            group by coalesce(i.distrito, 'Sin distrito') order by count(i) desc
            """)
    List<ConteoAgrupado> contarPorDistrito(Instant desde, Instant hasta);

    @Query("""
            select i.categoria.nombre as clave, count(i) as total from Incidente i
            where i.fechaCreacion >= :desde and i.fechaCreacion < :hasta
            group by i.categoria.nombre order by count(i) desc
            """)
    List<ConteoAgrupado> contarPorCategoria(Instant desde, Instant hasta);

    @Query("""
            select cast(i.estado as string) as clave, count(i) as total from Incidente i
            where i.fechaCreacion >= :desde and i.fechaCreacion < :hasta
            group by i.estado order by count(i) desc
            """)
    List<ConteoAgrupado> contarPorEstado(Instant desde, Instant hasta);

    interface ConteoAgrupado {
        String getClave();

        long getTotal();
    }
}
