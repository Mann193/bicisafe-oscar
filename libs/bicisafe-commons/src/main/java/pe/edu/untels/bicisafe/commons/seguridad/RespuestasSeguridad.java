package pe.edu.untels.bicisafe.commons.seguridad;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;

/** Respuestas 401 y 403 en el formato común de error. */
public final class RespuestasSeguridad {

    private RespuestasSeguridad() {
    }

    public static AuthenticationEntryPoint noAutenticado() {
        return (peticion, respuesta, excepcion) ->
                escribir(respuesta, 401, "Debes iniciar sesión para acceder a este recurso.");
    }

    public static AccessDeniedHandler accesoDenegado() {
        return (peticion, respuesta, excepcion) ->
                escribir(respuesta, 403, "No tienes permiso para realizar esta acción.");
    }

    private static void escribir(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        String id = CorrelacionId.actual();
        respuesta.getWriter().write("{\"mensaje\":\"" + mensaje + "\",\"errores\":null,\"correlacionId\":"
                + (id == null ? "null" : "\"" + id + "\"") + ",\"fecha\":\"" + Instant.now() + "\"}");
    }
}
