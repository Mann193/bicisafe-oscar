package pe.edu.untels.bicisafe.commons.seguridad;

/**
 * Roles del control de acceso (RBAC). VISITANTE es quien no envía token; SERVICIO es el
 * rol de los tokens que un microservicio presenta al llamar a otro (AD-05).
 */
public final class Roles {

    public static final String VISITANTE = "VISITANTE";
    public static final String CICLISTA = "CICLISTA";
    public static final String ADMIN = "ADMIN";
    public static final String SERVICIO = "SERVICIO";

    /** Nombre del claim del JWT que lleva el rol. */
    public static final String CLAIM_ROL = "rol";
    public static final String CLAIM_CORREO = "correo";
    public static final String CLAIM_NOMBRE = "nombre";
    /** Reputación del usuario al iniciar sesión (la usa ms-incidentes para el voto doble, HU-12). */
    public static final String CLAIM_REPUTACION = "reputacion";

    private Roles() {
    }
}
