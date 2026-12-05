package pe.edu.untels.bicisafe.alertas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Dirección de correo a la que ms-alertas envía las alertas. Llega con los eventos
 * UsuarioRegistrado y RecuperacionSolicitada y se borra con CuentaEliminada, así
 * ms-alertas no depende de una llamada síncrona a ms-usuarios para enviar correos.
 */
@Entity
@Table(name = "destinatario")
public class Destinatario {

    @Id
    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(nullable = false)
    private String correo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion;

    protected Destinatario() {
    }

    public Destinatario(UUID usuarioId, String correo, String nombre, Instant ahora) {
        this.usuarioId = usuarioId;
        this.correo = correo;
        this.nombre = nombre;
        this.fechaActualizacion = ahora;
    }

    public void actualizar(String correo, String nombre, Instant ahora) {
        this.correo = correo;
        this.nombre = nombre;
        this.fechaActualizacion = ahora;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public String getCorreo() {
        return correo;
    }

    public String getNombre() {
        return nombre;
    }
}
