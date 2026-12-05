package pe.edu.untels.bicisafe.commons.correlacion;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/** Toma (o genera) el ID de correlación de cada petición y lo deja en el MDC y en la respuesta. */
public class CorrelacionIdFiltro extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String id = CorrelacionId.normalizar(peticion.getHeader(CorrelacionId.ENCABEZADO));
        MDC.put(CorrelacionId.CLAVE_MDC, id);
        respuesta.setHeader(CorrelacionId.ENCABEZADO, id);
        try {
            cadena.doFilter(peticion, respuesta);
        } finally {
            MDC.remove(CorrelacionId.CLAVE_MDC);
        }
    }
}
