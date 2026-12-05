package pe.edu.untels.bicisafe.incidentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Parámetro comunitario editable por el administrador sin desplegar código (HU-18, AD-10). */
@Entity
@Table(name = "parametro")
public class Parametro {

    @Id
    @Column(length = 50)
    private String clave;

    @Column(nullable = false)
    private int valor;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(name = "valor_minimo", nullable = false)
    private int valorMinimo;

    @Column(name = "valor_maximo", nullable = false)
    private int valorMaximo;

    @Column(name = "actualizado_por")
    private UUID actualizadoPor;

    @Column(name = "fecha_actualizacion")
    private Instant fechaActualizacion;

    protected Parametro() {
    }

    public boolean admite(int nuevoValor) {
        return nuevoValor >= valorMinimo && nuevoValor <= valorMaximo;
    }

    public void actualizar(int nuevoValor, UUID administrador, Instant ahora) {
        this.valor = nuevoValor;
        this.actualizadoPor = administrador;
        this.fechaActualizacion = ahora;
    }

    public String getClave() {
        return clave;
    }

    public int getValor() {
        return valor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getValorMinimo() {
        return valorMinimo;
    }

    public int getValorMaximo() {
        return valorMaximo;
    }

    public UUID getActualizadoPor() {
        return actualizadoPor;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }
}
