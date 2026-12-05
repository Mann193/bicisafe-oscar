package pe.edu.untels.bicisafe.usuarios.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Cuenta de un ciclista o administrador. Los datos personales (correo y nombre) solo
 * viven en el esquema usuarios (restricción R5 del DAS).
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    public static final int REPUTACION_INICIAL = 15;
    public static final int REPUTACION_MINIMA = 0;
    public static final int REPUTACION_MAXIMA = 20;

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String correo;

    @Column(name = "hash_password", nullable = false)
    private String hashPassword;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RolUsuario rol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoUsuario estado;

    @Column(nullable = false)
    private int reputacion = REPUTACION_INICIAL;

    @Column(name = "fecha_registro", nullable = false)
    private Instant fechaRegistro;

    @Column(name = "fecha_verificacion")
    private Instant fechaVerificacion;

    protected Usuario() {
    }

    public static Usuario nuevoPendiente(String correo, String hashPassword, String nombre) {
        Usuario usuario = new Usuario();
        usuario.id = UUID.randomUUID();
        usuario.correo = correo;
        usuario.hashPassword = hashPassword;
        usuario.nombre = nombre;
        usuario.rol = RolUsuario.CICLISTA;
        usuario.estado = EstadoUsuario.PENDIENTE_VERIFICACION;
        return usuario;
    }

    public static Usuario administrador(String correo, String hashPassword, String nombre) {
        Usuario usuario = nuevoPendiente(correo, hashPassword, nombre);
        usuario.rol = RolUsuario.ADMIN;
        usuario.activar(Instant.now());
        return usuario;
    }

    public void activar(Instant ahora) {
        this.estado = EstadoUsuario.ACTIVO;
        this.fechaVerificacion = ahora;
    }

    public void cambiarNombre(String nuevoNombre) {
        this.nombre = nuevoNombre;
    }

    public void cambiarPassword(String nuevoHash) {
        this.hashPassword = nuevoHash;
    }

    /** Suma (o resta) puntos manteniendo la reputación entre 0 y 20 (HU-14). */
    public void ajustarReputacion(int puntos) {
        this.reputacion = Math.max(REPUTACION_MINIMA, Math.min(REPUTACION_MAXIMA, this.reputacion + puntos));
    }

    public boolean estaActivo() {
        return estado == EstadoUsuario.ACTIVO;
    }

    @PrePersist
    void alPersistir() {
        if (fechaRegistro == null) {
            fechaRegistro = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public String getCorreo() {
        return correo;
    }

    public String getHashPassword() {
        return hashPassword;
    }

    public String getNombre() {
        return nombre;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public EstadoUsuario getEstado() {
        return estado;
    }

    public int getReputacion() {
        return reputacion;
    }

    public Instant getFechaRegistro() {
        return fechaRegistro;
    }

    public Instant getFechaVerificacion() {
        return fechaVerificacion;
    }
}
