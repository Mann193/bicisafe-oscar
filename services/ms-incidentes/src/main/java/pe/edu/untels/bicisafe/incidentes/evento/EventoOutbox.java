package pe.edu.untels.bicisafe.incidentes.evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Evento pendiente de entregar (outbox transaccional, AD-04). Se guarda en la misma
 * transacción que el cambio de negocio y {@link PublicadorEventos} lo entrega después.
 */
@Entity
@Table(name = "evento_outbox")
public class EventoOutbox {

    public enum Estado { PENDIENTE, ENVIADO, FALLIDO }

    static final int MAXIMO_INTENTOS = 40;

    @Id
    private UUID id;

    @Column(nullable = false, length = 60)
    private String tipo;

    @Column(nullable = false, length = 40)
    private String destino;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String datos;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Estado estado = Estado.PENDIENTE;

    @Column(nullable = false)
    private int intentos;

    @Column(name = "proximo_intento", nullable = false)
    private Instant proximoIntento;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_envio")
    private Instant fechaEnvio;

    @Column(name = "ultimo_error", length = 300)
    private String ultimoError;

    protected EventoOutbox() {
    }

    public EventoOutbox(String tipo, String destino, String datos, Instant ahora) {
        this.id = UUID.randomUUID();
        this.tipo = tipo;
        this.destino = destino;
        this.datos = datos;
        this.fechaCreacion = ahora;
        this.proximoIntento = ahora;
    }

    public void marcarEnviado(Instant ahora) {
        this.estado = Estado.ENVIADO;
        this.fechaEnvio = ahora;
        this.ultimoError = null;
    }

    /** Programa un nuevo intento con espera creciente (2, 4, 8... segundos, máximo 2 min). */
    public void registrarFallo(String error, Instant ahora) {
        this.intentos++;
        this.ultimoError = error == null ? null : error.substring(0, Math.min(300, error.length()));
        if (intentos >= MAXIMO_INTENTOS) {
            this.estado = Estado.FALLIDO;
            return;
        }
        long segundos = Math.min(120, (long) Math.pow(2, Math.min(intentos, 10)));
        this.proximoIntento = ahora.plus(Duration.ofSeconds(segundos));
    }

    public UUID getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getDestino() {
        return destino;
    }

    public String getDatos() {
        return datos;
    }

    public Estado getEstado() {
        return estado;
    }

    public int getIntentos() {
        return intentos;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getProximoIntento() {
        return proximoIntento;
    }
}
