package pe.edu.untels.bicisafe.usuarios.domain;

/** Ciclo de vida de una cuenta: se registra pendiente y se activa al confirmar el correo. */
public enum EstadoUsuario {
    PENDIENTE_VERIFICACION,
    ACTIVO,
    BLOQUEADO
}
