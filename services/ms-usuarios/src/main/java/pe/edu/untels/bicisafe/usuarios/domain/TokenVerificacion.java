package pe.edu.untels.bicisafe.usuarios.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Token de un solo uso enviado por correo para activar la cuenta (HU-01). Vence en 24 horas. */
@Entity
@Table(name = "token_verificacion")
public class TokenVerificacion {

    public static final Duration VIGENCIA = Duration.ofHours(24);

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 36)
    private String token;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_expiracion", nullable = false)
    private Instant fechaExpiracion;

    @Column(name = "fecha_uso")
    private Instant fechaUso;

    protected TokenVerificacion() {
    }

    public static TokenVerificacion generar(Usuario usuario, Instant ahora) {
        TokenVerificacion nuevo = new TokenVerificacion();
        nuevo.id = UUID.randomUUID();
        nuevo.token = UUID.randomUUID().toString();
        nuevo.usuario = usuario;
        nuevo.fechaExpiracion = ahora.plus(VIGENCIA);
        return nuevo;
    }

    public boolean haExpirado(Instant ahora) {
        return ahora.isAfter(fechaExpiracion);
    }

    public boolean estaUsado() {
        return fechaUso != null;
    }

    public void marcarUsado(Instant ahora) {
        this.fechaUso = ahora;
    }

    public String getToken() {
        return token;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
