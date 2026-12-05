package pe.edu.untels.bicisafe.incidentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Registro de cada cambio de parámetro con usuario y fecha (HU-18, criterio 2). */
@Entity
@Table(name = "cambio_parametro")
public class CambioParametro {

    @Id
    private UUID id;

    @Column(nullable = false, length = 50)
    private String clave;

    @Column(name = "valor_anterior", nullable = false)
    private int valorAnterior;

    @Column(name = "valor_nuevo", nullable = false)
    private int valorNuevo;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false)
    private Instant fecha;

    protected CambioParametro() {
    }

    public CambioParametro(String clave, int valorAnterior, int valorNuevo, UUID usuarioId, Instant fecha) {
        this.id = UUID.randomUUID();
        this.clave = clave;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
        this.usuarioId = usuarioId;
        this.fecha = fecha;
    }

    public String getClave() {
        return clave;
    }

    public int getValorAnterior() {
        return valorAnterior;
    }

    public int getValorNuevo() {
        return valorNuevo;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public Instant getFecha() {
        return fecha;
    }
}
