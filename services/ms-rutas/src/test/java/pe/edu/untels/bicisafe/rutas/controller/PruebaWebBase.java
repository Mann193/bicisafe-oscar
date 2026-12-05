package pe.edu.untels.bicisafe.rutas.controller;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.rutas.config.ConfiguracionSeguridad;
import pe.edu.untels.bicisafe.rutas.service.RutaService;

@WebMvcTest(controllers = RutaController.class)
@Import({ConfiguracionSeguridad.class, ConvertidorRoles.class, ManejadorGlobalExcepciones.class})
public abstract class PruebaWebBase {

    @MockitoBean
    protected JwtDecoder jwtDecoder;
    @MockitoBean
    protected RutaService rutaService;
}
