package pe.edu.untels.bicisafe.incidentes.domain;

/**
 * Umbrales vigentes de la validación comunitaria. Se leen de la tabla de parámetros en
 * cada operación (AD-10), por eso un cambio del administrador se aplica sin desplegar.
 *
 * @param factorVigenciaConfirmado   un incidente confirmado vence a (vigencia de su categoría × factor)
 *                                   desde la última confirmación; con 2 h y factor 3 son las 6 h de HU-15
 * @param reputacionVotoDoble        reputación desde la que una confirmación cuenta doble (HU-12)
 */
public record ReglasComunitarias(
        int umbralConfirmacion,
        int umbralResolucion,
        int umbralAbuso,
        int factorVigenciaConfirmado,
        int reputacionVotoDoble) {

    public static ReglasComunitarias porDefecto() {
        return new ReglasComunitarias(3, 3, 3, 3, 20);
    }

    /** Peso de una confirmación según la reputación de quien vota. */
    public int pesoConfirmacion(Integer reputacion) {
        return reputacion != null && reputacion >= reputacionVotoDoble ? 2 : 1;
    }
}
