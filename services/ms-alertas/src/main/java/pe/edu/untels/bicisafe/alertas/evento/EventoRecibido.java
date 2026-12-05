package pe.edu.untels.bicisafe.alertas.evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Identificador de cada evento ya procesado (receptor idempotente, AD-04). */
@Entity
@Table(name = "evento_recibido")
public class EventoRecibido {

    @Id
    private UUID id;

    @Column(nullable = false, length = 60)
    private String tipo;

    @Column(nullable = false, length = 40)
    private String emisor;

    @Column(name = "fecha_recepcion", nullable = false)
    private Instant fechaRecepcion;

    protected EventoRecibido() {
    }

    public EventoRecibido(UUID id, String tipo, String emisor, Instant fechaRecepcion) {
        this.id = id;
        this.tipo = tipo;
        this.emisor = emisor;
        this.fechaRecepcion = fechaRecepcion;
    }
}
