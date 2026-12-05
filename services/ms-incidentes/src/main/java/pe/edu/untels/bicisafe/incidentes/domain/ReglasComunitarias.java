package pe.edu.untels.bicisafe.incidentes.domain;

import java.time.Duration;

/**
 * Umbrales vigentes de la validación comunitaria. Se leen de la tabla de parámetros en
 * cada operación (AD-10), por eso un cambio del administrador se aplica sin desplegar.
 */
public record ReglasComunitarias(
        int umbralConfirmacion,
        int umbralResolucion,
        int umbralAbuso,
        Duration vigenciaConfirmado) {

    public static ReglasComunitarias porDefecto() {
        return new ReglasComunitarias(3, 3, 3, Duration.ofHours(6));
    }
}
