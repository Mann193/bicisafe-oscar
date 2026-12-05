package pe.edu.untels.bicisafe.incidentes.domain;

import java.util.EnumSet;
import java.util.Set;

/** Estados de la validación comunitaria. Activos: Pendiente, En disputa y Confirmado. */
public enum EstadoIncidente {
    PENDIENTE,
    EN_DISPUTA,
    CONFIRMADO,
    RESUELTO,
    INVALIDO,
    EXPIRADO;

    public static final Set<EstadoIncidente> ACTIVOS = EnumSet.of(PENDIENTE, EN_DISPUTA, CONFIRMADO);

    public boolean esActivo() {
        return ACTIVOS.contains(this);
    }
}
