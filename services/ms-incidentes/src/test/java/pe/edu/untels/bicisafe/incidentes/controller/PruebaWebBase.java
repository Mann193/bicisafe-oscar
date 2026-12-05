package pe.edu.untels.bicisafe.incidentes.controller;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.incidentes.admin.CategoriaService;
import pe.edu.untels.bicisafe.incidentes.admin.EstadisticasIncidentesService;
import pe.edu.untels.bicisafe.incidentes.admin.ParametroService;
import pe.edu.untels.bicisafe.incidentes.config.ConfiguracionSeguridad;
import pe.edu.untels.bicisafe.incidentes.service.IncidenteService;

/** Contexto web de ms-incidentes con su configuración de seguridad real y servicios simulados. */
@WebMvcTest(controllers = {IncidenteController.class, AdminIncidenteController.class})
@Import({ConfiguracionSeguridad.class, ConvertidorRoles.class, ManejadorGlobalExcepciones.class})
public abstract class PruebaWebBase {

    @MockitoBean
    protected JwtDecoder jwtDecoder;
    @MockitoBean
    protected IncidenteService incidenteService;
    @MockitoBean
    protected CategoriaService categoriaService;
    @MockitoBean
    protected ParametroService parametroService;
    @MockitoBean
    protected EstadisticasIncidentesService estadisticasService;

    protected static RequestPostProcessor conRol(String rol, java.util.UUID id) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(j -> j.subject(id.toString()).claim("rol", rol))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }
}
