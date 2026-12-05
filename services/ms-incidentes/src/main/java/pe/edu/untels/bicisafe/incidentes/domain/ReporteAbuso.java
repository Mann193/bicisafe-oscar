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

/** Reporte de un incidente falso, duplicado u ofensivo (HU-14). Uno por usuario e incidente. */
@Entity
@Table(name = "reporte_abuso", uniqueConstraints = @UniqueConstraint(name = "uq_reporte_abuso_usuario",
        columnNames = {"incidente_id", "usuario_id"}))
public class ReporteAbuso {

    @Id
    private UUID id;

    @Column(name = "incidente_id", nullable = false)
    private UUID incidenteId;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotivoAbuso motivo;

    @Column(length = 200)
    private String comentario;

    @Column(nullable = false)
    private Instant fecha;

    protected ReporteAbuso() {
    }

    public ReporteAbuso(UUID incidenteId, UUID usuarioId, MotivoAbuso motivo, String comentario, Instant fecha) {
        this.id = UUID.randomUUID();
        this.incidenteId = incidenteId;
        this.usuarioId = usuarioId;
        this.motivo = motivo;
        this.comentario = comentario;
        this.fecha = fecha;
    }
}
