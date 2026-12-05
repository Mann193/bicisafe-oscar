package pe.edu.untels.bicisafe.incidentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/**
 * Voto de un usuario sobre un incidente. La restricción única (incidente, usuario) impide
 * votar dos veces, aunque se intente con otro tipo de voto (Tabla 7: integridad).
 */
@Entity
@Table(name = "voto", uniqueConstraints = @UniqueConstraint(name = "uq_voto_usuario",
        columnNames = {"incidente_id", "usuario_id"}))
public class Voto {

    @Id
    private UUID id;

    @Column(name = "incidente_id", nullable = false)
    private UUID incidenteId;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVoto tipo;

    @Column(nullable = false)
    private Instant fecha;

    @Column(name = "correlacion_id", length = 64)
    private String correlacionId;

    /** 2 si la confirmación vino de un usuario con reputación máxima (HU-12). */
    @Column(nullable = false)
    private int peso = 1;

    protected Voto() {
    }

    public Voto(UUID incidenteId, UUID usuarioId, TipoVoto tipo, Instant fecha, String correlacionId) {
        this.id = UUID.randomUUID();
        this.incidenteId = incidenteId;
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.fecha = fecha;
        this.correlacionId = correlacionId;
    }

    public Voto conPeso(int nuevoPeso) {
        this.peso = nuevoPeso;
        return this;
    }

    public int getPeso() {
        return peso;
    }

    public UUID getIncidenteId() {
        return incidenteId;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public TipoVoto getTipo() {
        return tipo;
    }
}
