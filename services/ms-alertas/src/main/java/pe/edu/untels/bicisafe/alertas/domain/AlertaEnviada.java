package pe.edu.untels.bicisafe.alertas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Alerta enviada: un correo por ruta guardada afectada y por incidente (HU-17, criterio 3). */
@Entity
@Table(name = "alerta_enviada", uniqueConstraints = @UniqueConstraint(name = "uq_alerta_incidente_ruta",
        columnNames = {"incidente_id", "ruta_id"}))
public class AlertaEnviada {

    @Id
    private UUID id;

    @Column(name = "incidente_id", nullable = false)
    private UUID incidenteId;

    @Column(name = "ruta_id", nullable = false)
    private UUID rutaId;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false)
    private Instant fecha;

    protected AlertaEnviada() {
    }

    public AlertaEnviada(UUID incidenteId, UUID rutaId, UUID usuarioId, Instant fecha) {
        this.id = UUID.randomUUID();
        this.incidenteId = incidenteId;
        this.rutaId = rutaId;
        this.usuarioId = usuarioId;
        this.fecha = fecha;
    }
}
