package pe.edu.untels.bicisafe.alertas.controller;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pe.edu.untels.bicisafe.alertas.config.ConfiguracionSeguridad;
import pe.edu.untels.bicisafe.alertas.evento.ProcesadorEventos;
import pe.edu.untels.bicisafe.alertas.evento.ReceptorEventos;
import pe.edu.untels.bicisafe.alertas.service.RutaGuardadaService;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;

@WebMvcTest(controllers = {RutaGuardadaController.class, ReceptorEventos.class})
@Import({ConfiguracionSeguridad.class, ConvertidorRoles.class, ManejadorGlobalExcepciones.class})
public abstract class PruebaWebBase {

    @MockitoBean
    protected JwtDecoder jwtDecoder;
    @MockitoBean
    protected RutaGuardadaService rutaGuardadaService;
    @MockitoBean
    protected ProcesadorEventos procesadorEventos;

    protected static RequestPostProcessor conRol(String rol, java.util.UUID id) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(j -> j.subject(id.toString()).claim("rol", rol))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }
}
