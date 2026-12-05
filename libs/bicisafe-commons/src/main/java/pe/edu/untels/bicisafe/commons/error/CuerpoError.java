package pe.edu.untels.bicisafe.commons.error;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Formato único de error de todos los microservicios: mensaje legible, errores por campo
 * (opcional), ID de correlación para rastrear la petición en los registros y fecha.
 */
public record CuerpoError(String mensaje, Map<String, String> errores, String correlacionId, Instant fecha) {

    public static CuerpoError de(String mensaje, String correlacionId) {
        return new CuerpoError(mensaje, null, correlacionId, Instant.now());
    }

    public static CuerpoError deCampo(String campo, String mensaje, String correlacionId) {
        Map<String, String> errores = new LinkedHashMap<>();
        errores.put(campo, mensaje);
        return new CuerpoError(mensaje, errores, correlacionId, Instant.now());
    }

    public static CuerpoError deCampos(String mensaje, Map<String, String> errores, String correlacionId) {
        return new CuerpoError(mensaje, errores, correlacionId, Instant.now());
    }
}
