package pe.edu.untels.bicisafe.incidentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/**
 * Incidente reportado por la comunidad, con su máquina de estados (HU-11 a HU-15).
 * La ubicación se guarda como geometría PostGIS (AD-09) para las consultas espaciales.
 */
@Entity
@Table(name = "incidente")
public class Incidente {

    private static final GeometryFactory GEOMETRIAS = new GeometryFactory(new PrecisionModel(), 4326);

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 120)
    private String descripcion;

    @Column(name = "ubicacion_texto", nullable = false, length = 200)
    private String ubicacionTexto;

    @Column(length = 80)
    private String distrito;

    @Column(nullable = false, columnDefinition = "geometry(Point,4326)")
    private Point ubicacion;

    /** Ruta del objeto en el almacén de fotos (AD-12); en la base de datos nunca va la imagen. */
    @Column(name = "foto_ruta", length = 300)
    private String fotoRuta;

    /** Solo el identificador del autor: los datos personales viven en ms-usuarios (R5). */
    @Column(name = "autor_id")
    private UUID autorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoIncidente estado;

    @Column(nullable = false)
    private int confirmaciones;

    @Column(name = "marcas_ya_no_existe", nullable = false)
    private int marcasYaNoExiste;

    @Column(name = "reportes_abuso", nullable = false)
    private int reportesAbuso;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_ultima_confirmacion")
    private Instant fechaUltimaConfirmacion;

    @Column(name = "fecha_expiracion", nullable = false)
    private Instant fechaExpiracion;

    @Column(name = "fecha_cierre")
    private Instant fechaCierre;

    @Version
    private long version;

    protected Incidente() {
    }

    /** Nuevo reporte: queda Pendiente y el autor cuenta como la primera confirmación (HU-12). */
    public static Incidente reportar(Categoria categoria, String titulo, String descripcion, String ubicacionTexto,
                                     String distrito, double latitud, double longitud, UUID autorId, Instant ahora) {
        Incidente incidente = new Incidente();
        incidente.id = UUID.randomUUID();
        incidente.categoria = categoria;
        incidente.titulo = titulo;
        incidente.descripcion = descripcion;
        incidente.ubicacionTexto = ubicacionTexto;
        incidente.distrito = distrito;
        incidente.ubicacion = GEOMETRIAS.createPoint(new Coordinate(longitud, latitud));
        incidente.autorId = autorId;
        incidente.estado = EstadoIncidente.PENDIENTE;
        incidente.confirmaciones = 1;
        incidente.fechaCreacion = ahora;
        incidente.fechaExpiracion = ahora.plus(Duration.ofMinutes(categoria.getVigenciaMinutos()));
        return incidente;
    }

    /** Vigente = estado activo y fecha de expiración futura (AD-13: se filtra en cada consulta). */
    public boolean estaVigente(Instant ahora) {
        return estado.esActivo() && ahora.isBefore(fechaExpiracion);
    }

    /**
     * Registra una confirmación. Devuelve {@code true} si con ella el incidente pasa a
     * Confirmado (en ese momento se publica el evento IncidenteConfirmado).
     */
    public boolean confirmar(ReglasComunitarias reglas, Instant ahora) {
        return confirmar(reglas, ahora, 1);
    }

    /** @param peso 2 si quien confirma tiene la reputación máxima (HU-12); si no, 1 */
    public boolean confirmar(ReglasComunitarias reglas, Instant ahora, int peso) {
        confirmaciones += peso;
        fechaUltimaConfirmacion = ahora;
        boolean pasaAConfirmado = estado != EstadoIncidente.CONFIRMADO && confirmaciones >= reglas.umbralConfirmacion();
        if (pasaAConfirmado) {
            estado = EstadoIncidente.CONFIRMADO;
        }
        if (estado == EstadoIncidente.CONFIRMADO) {
            // HU-15: confirmado, vence (vigencia de su categoría × factor) después de la última
            // confirmación; con los valores por defecto, 2 h × 3 = 6 h.
            fechaExpiracion = ahora.plus(Duration.ofMinutes((long) categoria.getVigenciaMinutos()
                    * reglas.factorVigenciaConfirmado()));
        } else {
            recalcularDisputa();
        }
        return pasaAConfirmado;
    }

    /** Registra una marca «ya no existe». Devuelve {@code true} si pasa a Resuelto (HU-13). */
    public boolean marcarYaNoExiste(ReglasComunitarias reglas, Instant ahora) {
        marcasYaNoExiste++;
        if (marcasYaNoExiste >= reglas.umbralResolucion()) {
            estado = EstadoIncidente.RESUELTO;
            fechaCierre = ahora;
            return true;
        }
        recalcularDisputa();
        return false;
    }

    /** Registra un reporte de abuso. Devuelve {@code true} si pasa a Inválido (HU-14). */
    public boolean reportarAbuso(ReglasComunitarias reglas, Instant ahora) {
        reportesAbuso++;
        if (estado != EstadoIncidente.INVALIDO && reportesAbuso >= reglas.umbralAbuso()) {
            estado = EstadoIncidente.INVALIDO;
            fechaCierre = ahora;
            return true;
        }
        return false;
    }

    /** Consolida el estado Expirado cuando venció la vigencia (HU-15). */
    public boolean expirarSiVencio(Instant ahora) {
        if (estado.esActivo() && !ahora.isBefore(fechaExpiracion)) {
            estado = EstadoIncidente.EXPIRADO;
            fechaCierre = fechaExpiracion;
            return true;
        }
        return false;
    }

    public void asignarFoto(String ruta) {
        this.fotoRuta = ruta;
    }

    /** En disputa: hay confirmaciones de otros usuarios y también marcas «ya no existe». */
    private void recalcularDisputa() {
        if (estado == EstadoIncidente.CONFIRMADO || !estado.esActivo()) {
            return;
        }
        estado = (confirmaciones > 1 && marcasYaNoExiste > 0) ? EstadoIncidente.EN_DISPUTA : EstadoIncidente.PENDIENTE;
    }

    public double getLatitud() {
        return ubicacion.getY();
    }

    public double getLongitud() {
        return ubicacion.getX();
    }

    public UUID getId() {
        return id;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getUbicacionTexto() {
        return ubicacionTexto;
    }

    public String getDistrito() {
        return distrito;
    }

    public String getFotoRuta() {
        return fotoRuta;
    }

    public UUID getAutorId() {
        return autorId;
    }

    public EstadoIncidente getEstado() {
        return estado;
    }

    public int getConfirmaciones() {
        return confirmaciones;
    }

    public int getMarcasYaNoExiste() {
        return marcasYaNoExiste;
    }

    public int getReportesAbuso() {
        return reportesAbuso;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaUltimaConfirmacion() {
        return fechaUltimaConfirmacion;
    }

    public Instant getFechaExpiracion() {
        return fechaExpiracion;
    }

    public Instant getFechaCierre() {
        return fechaCierre;
    }
}
