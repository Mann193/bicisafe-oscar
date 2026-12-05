package pe.edu.untels.bicisafe.commons.correlacion;

import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/**
 * ID de correlación: lo crea el API Gateway, viaja en el encabezado {@value #ENCABEZADO}
 * entre servicios y se registra en cada línea de log (clave MDC {@value #CLAVE_MDC}).
 */
public final class CorrelacionId {

    public static final String ENCABEZADO = "X-Correlation-Id";
    public static final String CLAVE_MDC = "correlacionId";
    private static final Pattern FORMATO_VALIDO = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private CorrelacionId() {
    }

    /** Devuelve el ID recibido si es válido; si no, genera uno nuevo. */
    public static String normalizar(String recibido) {
        if (recibido != null && FORMATO_VALIDO.matcher(recibido).matches()) {
            return recibido;
        }
        return UUID.randomUUID().toString();
    }

    /** ID de la petición en curso (o {@code null} fuera de una petición). */
    public static String actual() {
        return MDC.get(CLAVE_MDC);
    }
}
