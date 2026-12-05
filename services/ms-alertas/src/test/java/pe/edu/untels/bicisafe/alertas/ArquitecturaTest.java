package pe.edu.untels.bicisafe.alertas;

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
        classes().that().resideInAPackage("..alertas.controller..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "..alertas.controller..", "..alertas.service..", "..alertas.dto..",
                        "pe.edu.untels.bicisafe.commons..", "java..", "jakarta..", "org.springframework..")
                .check(CLASES);
    }

    @Test
    void serviceNoDependeDeController() {
        noClasses().that().resideInAPackage("..alertas.service..")
                .should().dependOnClassesThat().resideInAPackage("..alertas.controller..")
                .check(CLASES);
    }

    @Test
    void domainNoDependeDeSpringWeb() {
        noClasses().that().resideInAPackage("..alertas.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
                .check(CLASES);
    }

    @Test
    void noDependeDeOtrosServicios() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.alertas..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "pe.edu.untels.bicisafe.rutas..", "pe.edu.untels.bicisafe.usuarios..", "pe.edu.untels.bicisafe.incidentes..",
                        "pe.edu.untels.bicisafe.gateway..")
                .check(CLASES);
    }

    @Test
    void integracionImplementaInterfacesDeNegocio() {
        classes().that().resideInAPackage("..alertas.integracion..").and().haveSimpleNameEndingWith("Adapter")
                .should().implement(pe.edu.untels.bicisafe.alertas.service.ServicioCorreo.class)
                .check(CLASES);
    }

    @Test
    void commonsNoContieneClasesDelDominio() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.commons..")
                .should().dependOnClassesThat().resideInAnyPackage("pe.edu.untels.bicisafe.alertas..")
                .orShould().beAnnotatedWith(jakarta.persistence.Entity.class)
                .check(CLASES);
    }
}
