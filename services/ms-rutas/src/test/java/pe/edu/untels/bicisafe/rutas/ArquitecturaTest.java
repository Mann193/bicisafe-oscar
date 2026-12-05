package pe.edu.untels.bicisafe.rutas;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/** Reglas de dependencia de la Tabla 17 del DAS aplicadas a ms-incidentes. */
class ArquitecturaTest {

    private static final JavaClasses CLASES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("pe.edu.untels.bicisafe");

    @Test
    void controllerSoloDependeDeServiceYDto() {
        classes().that().resideInAPackage("..rutas.controller..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "..rutas.controller..", "..rutas.service..", "..rutas.dto..",
                        "pe.edu.untels.bicisafe.commons..", "java..", "jakarta..", "org.springframework..")
                .check(CLASES);
    }

    @Test
    void serviceNoDependeDeController() {
        noClasses().that().resideInAPackage("..rutas.service..")
                .should().dependOnClassesThat().resideInAPackage("..rutas.controller..")
                .check(CLASES);
    }

    @Test
    void elClienteDeIncidentesImplementaSuPuerto() {
        classes().that().haveSimpleName("IncidentesClient")
                .should().implement(pe.edu.untels.bicisafe.rutas.service.ProveedorIncidentes.class)
                .check(CLASES);
    }

    @Test
    void domainNoDependeDeSpringWeb() {
        noClasses().that().resideInAPackage("..rutas.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
                .check(CLASES);
    }

    @Test
    void noDependeDeOtrosServicios() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.rutas..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "pe.edu.untels.bicisafe.incidentes..", "pe.edu.untels.bicisafe.usuarios..", "pe.edu.untels.bicisafe.alertas..",
                        "pe.edu.untels.bicisafe.gateway..")
                .check(CLASES);
    }

    @Test
    void integracionImplementaInterfacesDeNegocio() {
        classes().that().resideInAPackage("..rutas.integracion..").and().haveSimpleNameEndingWith("Adapter")
                .should().implement(pe.edu.untels.bicisafe.rutas.service.ProveedorRutas.class)
                .check(CLASES);
    }

    @Test
    void commonsNoContieneClasesDelDominio() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.commons..")
                .should().dependOnClassesThat().resideInAnyPackage("pe.edu.untels.bicisafe.rutas..")
                                .check(CLASES);
    }
}
