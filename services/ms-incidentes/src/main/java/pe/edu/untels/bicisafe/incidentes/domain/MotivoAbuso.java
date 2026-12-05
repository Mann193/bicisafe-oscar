package pe.edu.untels.bicisafe.incidentes.domain;

/** Motivos para reportar un incidente inapropiado (HU-14). */
public enum MotivoAbuso {
    FALSO,
    DUPLICADO,
    OFENSIVO,
    OTRO;

    public static MotivoAbuso desde(String valor) {
        if (valor == null) {
            return OTRO;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OTRO;
        }
    }
}
