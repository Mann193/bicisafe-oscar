package pe.edu.untels.bicisafe.incidentes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Categoría de incidente gestionada por el administrador (HU-19). Una categoría
 * desactivada no se ofrece en reportes nuevos, pero los existentes la conservan.
 */
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String icono;

    /** Vigencia de un reporte de esta categoría mientras no llega a Confirmado (HU-15, HU-19). */
    @Column(name = "vigencia_minutos", nullable = false)
    private int vigenciaMinutos;

    @Column(nullable = false)
    private boolean activa = true;

    protected Categoria() {
    }

    public Categoria(String codigo, String nombre, String icono, int vigenciaMinutos) {
        this.id = UUID.randomUUID();
        this.codigo = codigo;
        this.nombre = nombre;
        this.icono = icono;
        this.vigenciaMinutos = vigenciaMinutos;
    }

    public void actualizar(String nombre, String icono, int vigenciaMinutos, boolean activa) {
        this.nombre = nombre;
        this.icono = icono;
        this.vigenciaMinutos = vigenciaMinutos;
        this.activa = activa;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getIcono() {
        return icono;
    }

    public int getVigenciaMinutos() {
        return vigenciaMinutos;
    }

    public boolean isActiva() {
        return activa;
    }
}
