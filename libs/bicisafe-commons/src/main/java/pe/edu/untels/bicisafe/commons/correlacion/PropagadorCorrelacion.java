package pe.edu.untels.bicisafe.commons.correlacion;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Reenvía el ID de correlación en las llamadas HTTP de un servicio a otro. */
public class PropagadorCorrelacion implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest peticion, byte[] cuerpo, ClientHttpRequestExecution ejecucion)
            throws IOException {
        String id = CorrelacionId.actual();
        if (id != null && peticion.getHeaders().getFirst(CorrelacionId.ENCABEZADO) == null) {
            peticion.getHeaders().set(CorrelacionId.ENCABEZADO, id);
        }
        return ejecucion.execute(peticion, cuerpo);
    }
}
