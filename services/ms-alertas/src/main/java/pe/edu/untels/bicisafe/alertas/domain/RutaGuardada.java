package pe.edu.untels.bicisafe.alertas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.PrecisionModel;

/**
 * Ruta frecuente de un ciclista (HU-16). El trazado se guarda como geometría PostGIS para
 * buscar las rutas afectadas por un incidente confirmado (HU-17, AD-09).
 */
@Entity
@Table(name = "ruta_guardada")
public class RutaGuardada {

    private static final GeometryFactory GEOMETRIAS = new GeometryFactory(new PrecisionModel(), 4326);

    @Id
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "origen_nombre", length = 200)
    private String origenNombre;

    @Column(name = "destino_nombre", length = 200)
    private String destinoNombre;

    @Column(name = "distancia_km", nullable = false)
    private double distanciaKm;

    @Column(name = "duracion_min", nullable = false)
    private long duracionMin;

    @Column(nullable = false, columnDefinition = "geometry(LineString,4326)")
    private LineString trazado;

    @Column(name = "alertas_activas", nullable = false)
    private boolean alertasActivas = true;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    protected RutaGuardada() {
    }

    /** @param puntos pares [latitud, longitud] en orden de recorrido (al menos dos) */
    public static RutaGuardada nueva(UUID usuarioId, String nombre, String origenNombre, String destinoNombre,
                                     double distanciaKm, long duracionMin, List<double[]> puntos, Instant ahora) {
        RutaGuardada ruta = new RutaGuardada();
        ruta.id = UUID.randomUUID();
        ruta.usuarioId = usuarioId;
        ruta.nombre = nombre;
        ruta.origenNombre = origenNombre;
        ruta.destinoNombre = destinoNombre;
        ruta.distanciaKm = distanciaKm;
        ruta.duracionMin = duracionMin;
        Coordinate[] coordenadas = puntos.stream()
                .map(p -> new Coordinate(p[1], p[0]))
                .toArray(Coordinate[]::new);
        ruta.trazado = GEOMETRIAS.createLineString(coordenadas);
        ruta.fechaCreacion = ahora;
        return ruta;
    }

    public void cambiarAlertas(boolean activas) {
        this.alertasActivas = activas;
    }

    public boolean perteneceA(UUID usuario) {
        return usuarioId.equals(usuario);
    }

    /** Puntos del trazado como pares [latitud, longitud]. */
    public List<double[]> puntos() {
        List<double[]> resultado = new ArrayList<>(trazado.getNumPoints());
        for (Coordinate c : trazado.getCoordinates()) {
            resultado.add(new double[] {c.y, c.x});
        }
        return resultado;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public String getNombre() {
        return nombre;
    }

    public String getOrigenNombre() {
        return origenNombre;
    }

    public String getDestinoNombre() {
        return destinoNombre;
    }

    public double getDistanciaKm() {
        return distanciaKm;
    }

    public long getDuracionMin() {
        return duracionMin;
    }

    public boolean isAlertasActivas() {
        return alertasActivas;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }
}
