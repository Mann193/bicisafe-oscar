package pe.edu.untels.bicisafe.commons.seguridad;

import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Añade el token de servicio a cada llamada entre microservicios. */
public class InterceptorTokenServicio implements ClientHttpRequestInterceptor {

    private final ClienteTokenServicio clienteToken;

    public InterceptorTokenServicio(ClienteTokenServicio clienteToken) {
        this.clienteToken = clienteToken;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest peticion, byte[] cuerpo, ClientHttpRequestExecution ejecucion)
            throws IOException {
        peticion.getHeaders().set(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken.obtener());
        ClientHttpResponse respuesta = ejecucion.execute(peticion, cuerpo);
        if (respuesta.getStatusCode().value() == 401) {
            clienteToken.invalidar();
        }
        return respuesta;
    }
}
