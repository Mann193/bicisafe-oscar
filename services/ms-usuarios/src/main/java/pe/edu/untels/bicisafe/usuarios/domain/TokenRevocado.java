package pe.edu.untels.bicisafe.usuarios.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** JWT cerrado con «Cerrar sesión» (HU-02): deja de valer aunque no haya vencido. */
@Entity
@Table(name = "token_revocado")
public class TokenRevocado {

    @Id
    @Column(length = 64)
    private String jti;

    @Column(nullable = false)
    private Instant expira;

    protected TokenRevocado() {
    }

    public TokenRevocado(String jti, Instant expira) {
        this.jti = jti;
        this.expira = expira;
    }

    public String getJti() {
        return jti;
    }

    public Instant getExpira() {
        return expira;
    }
}
