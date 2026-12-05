package pe.edu.untels.bicisafe.incidentes;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;
import pe.edu.untels.bicisafe.incidentes.controller.PruebaWebBase;

/** Prueba de contrato: los controladores exponen exactamente docs/api/ms-incidentes.yaml. */
class ContratoApiTest extends PruebaWebBase {

    @Autowired
    private RequestMappingHandlerMapping mapeos;

    @Test
    @SuppressWarnings("unchecked")
    void losControladoresCumplenElContratoOpenApi() throws Exception {
        Set<String> implementadas = new TreeSet<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mapeos.getHandlerMethods().entrySet()) {
            if (!e.getValue().getBeanType().getPackageName().startsWith("pe.edu.untels.bicisafe")) {
                continue;
            }
            for (String ruta : e.getKey().getPatternValues()) {
                e.getKey().getMethodsCondition().getMethods()
                        .forEach(m -> implementadas.add(m.name() + " " + ruta.replaceAll("\\{(\\w+):[^}]*}", "{$1}")));
            }
        }
        Set<String> contrato = new TreeSet<>();
        try (InputStream entrada = Files.newInputStream(Path.of("../../docs/api/ms-incidentes.yaml"))) {
            Map<String, Object> documento = new Yaml().load(entrada);
            ((Map<String, Map<String, Object>>) documento.get("paths")).forEach((ruta, metodos) ->
                    metodos.keySet().forEach(m -> contrato.add(m.toUpperCase() + " " + ruta)));
        }
        assertThat(implementadas).isEqualTo(contrato);
    }
}
