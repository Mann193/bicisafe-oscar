package pe.edu.untels.bicisafe.usuarios.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** Construye los enlaces de la SPA que viajan en los correos. */
@Component
public class EnlacesFrontend {

    private final String urlBase;

    public EnlacesFrontend(@Value("${bicisafe.frontend.url:http://localhost:3000}") String urlBase) {
        this.urlBase = urlBase;
    }

    public String verificacion(String token) {
        return UriComponentsBuilder.fromUriString(urlBase).queryParam("token", token).encode().toUriString();
    }

    public String recuperacion(String token) {
        return UriComponentsBuilder.fromUriString(urlBase).queryParam("resetToken", token).encode().toUriString();
    }
}
