package pe.edu.untels.bicisafe.usuarios;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.usuarios.controller.AdminUsuarioController;
import pe.edu.untels.bicisafe.usuarios.controller.AuthController;
import pe.edu.untels.bicisafe.usuarios.controller.UsuarioController;
import pe.edu.untels.bicisafe.usuarios.evento.ProcesadorEventos;
import pe.edu.untels.bicisafe.usuarios.evento.ReceptorEventos;
import pe.edu.untels.bicisafe.usuarios.seguridad.ClavesFirma;
import pe.edu.untels.bicisafe.usuarios.seguridad.ConfiguracionSeguridad;
import pe.edu.untels.bicisafe.usuarios.seguridad.EmisorJwt;
import pe.edu.untels.bicisafe.usuarios.service.EstadisticasUsuariosService;
import pe.edu.untels.bicisafe.usuarios.service.ServicioAutenticacion;
import pe.edu.untels.bicisafe.usuarios.service.ServicioPerfil;
import pe.edu.untels.bicisafe.usuarios.service.ServicioRegistro;

/**
 * Prueba de contrato (Tabla 22): los controladores exponen exactamente las operaciones de
 * docs/api/ms-usuarios.yaml. Un endpoint nuevo o eliminado sin actualizar el contrato
 * hace fallar el build.
 */
@WebMvcTest(controllers = {AuthController.class, UsuarioController.class, AdminUsuarioController.class,
        ReceptorEventos.class})
@Import({ConfiguracionSeguridad.class, ClavesFirma.class, EmisorJwt.class, ConvertidorRoles.class,
        ManejadorGlobalExcepciones.class})
class ContratoApiTest {

    @Autowired
    private RequestMappingHandlerMapping mapeos;

    @MockitoBean
    private ServicioRegistro servicioRegistro;
    @MockitoBean
    private ServicioAutenticacion servicioAutenticacion;
    @MockitoBean
    private ServicioPerfil servicioPerfil;
    @MockitoBean
    private EstadisticasUsuariosService estadisticas;
    @MockitoBean
    private ProcesadorEventos procesadorEventos;
    @MockitoBean
    private pe.edu.untels.bicisafe.usuarios.service.RevocacionService revocacionService;
    @MockitoBean
    private pe.edu.untels.bicisafe.usuarios.repository.TokenRevocadoRepository tokenRevocadoRepository;

    @Test
    void losControladoresCumplenElContratoOpenApi() throws Exception {
        assertThat(operacionesImplementadas()).isEqualTo(operacionesDelContrato("ms-usuarios"));
    }

    private Set<String> operacionesImplementadas() {
        Set<String> operaciones = new TreeSet<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mapeos.getHandlerMethods().entrySet()) {
            if (!e.getValue().getBeanType().getPackageName().startsWith("pe.edu.untels.bicisafe")) {
                continue;
            }
            for (String ruta : e.getKey().getPatternValues()) {
                e.getKey().getMethodsCondition().getMethods()
                        .forEach(m -> operaciones.add(m.name() + " " + ruta.replaceAll("\\{(\\w+):[^}]*}", "{$1}")));
            }
        }
        return operaciones;
    }

    @SuppressWarnings("unchecked")
    static Set<String> operacionesDelContrato(String servicio) throws Exception {
        Path archivo = Path.of("../../docs/api/" + servicio + ".yaml");
        Set<String> operaciones = new TreeSet<>();
        try (InputStream entrada = Files.newInputStream(archivo)) {
            Map<String, Object> documento = new Yaml().load(entrada);
            Map<String, Map<String, Object>> rutas = (Map<String, Map<String, Object>>) documento.get("paths");
            rutas.forEach((ruta, metodos) -> metodos.keySet()
                    .forEach(m -> operaciones.add(m.toUpperCase() + " " + ruta)));
        }
        return operaciones;
    }
}
