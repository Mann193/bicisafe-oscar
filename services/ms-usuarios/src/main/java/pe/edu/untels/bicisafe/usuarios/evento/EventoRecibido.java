package pe.edu.untels.bicisafe.usuarios.evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Identificador de cada evento ya procesado, para ignorar duplicados (receptor idempotente). */
@Entity
@Table(name = "evento_recibido")
public class EventoRecibido {

    @Id
    private UUID id;

    @Column(nullable = false, length = 60)
    private String tipo;

    @Column(name = "fecha_recepcion", nullable = false)
    private Instant fechaRecepcion;

    protected EventoRecibido() {
    }

    public EventoRecibido(UUID id, String tipo, Instant fechaRecepcion) {
        this.id = id;
        this.tipo = tipo;
        this.fechaRecepcion = fechaRecepcion;
    }
}
