package pe.edu.untels.bicisafe.incidentes;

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
        classes().that().resideInAPackage("..incidentes.controller..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "..incidentes.controller..", "..incidentes.service..", "..incidentes.admin..", "..incidentes.dto..",
                        "pe.edu.untels.bicisafe.commons..", "java..", "jakarta..", "org.springframework..")
                .check(CLASES);
    }

    @Test
    void serviceNoDependeDeController() {
        noClasses().that().resideInAPackage("..incidentes.service..")
                .should().dependOnClassesThat().resideInAPackage("..incidentes.controller..")
                .check(CLASES);
    }

    @Test
    void domainNoDependeDeSpringWeb() {
        noClasses().that().resideInAPackage("..incidentes.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
                .check(CLASES);
    }

    @Test
    void noDependeDeOtrosServicios() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.incidentes..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "pe.edu.untels.bicisafe.rutas..", "pe.edu.untels.bicisafe.usuarios..",
                        "pe.edu.untels.bicisafe.alertas..", "pe.edu.untels.bicisafe.gateway..")
                .check(CLASES);
    }

    @Test
    void integracionImplementaInterfacesDeNegocio() {
        classes().that().resideInAPackage("..incidentes.integracion..").and().haveSimpleNameEndingWith("Adapter")
                .should().implement(pe.edu.untels.bicisafe.incidentes.service.AlmacenFotos.class)
                .check(CLASES);
    }

    @Test
    void commonsNoContieneClasesDelDominio() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.commons..")
                .should().dependOnClassesThat().resideInAnyPackage("pe.edu.untels.bicisafe.incidentes..")
                .orShould().beAnnotatedWith(jakarta.persistence.Entity.class)
                .check(CLASES);
    }
}
