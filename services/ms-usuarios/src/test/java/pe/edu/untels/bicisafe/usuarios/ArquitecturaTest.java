package pe.edu.untels.bicisafe.usuarios;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/** Reglas de dependencia de la Tabla 17 del DAS aplicadas a ms-usuarios. */
class ArquitecturaTest {

    private static final JavaClasses CLASES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("pe.edu.untels.bicisafe");

    @Test
    void controllerSoloDependeDeServiceYDto() {
        classes().that().resideInAPackage("..usuarios.controller..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "..usuarios.controller..", "..usuarios.service..", "..usuarios.dto..",
                        "pe.edu.untels.bicisafe.commons..", "java..", "jakarta..", "org.springframework..")
                .check(CLASES);
    }

    @Test
    void serviceNoDependeDeController() {
        noClasses().that().resideInAPackage("..usuarios.service..")
                .should().dependOnClassesThat().resideInAPackage("..usuarios.controller..")
                .check(CLASES);
    }

    @Test
    void domainNoDependeDeSpringWeb() {
        noClasses().that().resideInAPackage("..usuarios.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
                .check(CLASES);
    }

    @Test
    void noDependeDeOtrosServicios() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.usuarios..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "pe.edu.untels.bicisafe.rutas..", "pe.edu.untels.bicisafe.incidentes..",
                        "pe.edu.untels.bicisafe.alertas..", "pe.edu.untels.bicisafe.gateway..")
                .check(CLASES);
    }

    @Test
    void commonsNoContieneClasesDelDominio() {
        noClasses().that().resideInAPackage("pe.edu.untels.bicisafe.commons..")
                .should().dependOnClassesThat().resideInAnyPackage("pe.edu.untels.bicisafe.usuarios..")
                .orShould().beAnnotatedWith(jakarta.persistence.Entity.class)
                .check(CLASES);
    }
}
