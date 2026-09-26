package com.curso.hexagonal.bootloader.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Suite de Pruebas de Arquitectura con ArchUnit.
 * 
 * Estas pruebas se ejecutan en cada compilación (mvn test) y garantizan matemáticamente
 * que ningún desarrollador rompa los principios de la Arquitectura Hexagonal:
 * 
 * 1. El Dominio debe ser 100% puro: no depende de Spring, JPA, ni infraestructura.
 * 2. La Capa de Aplicación no depende de infraestructura ni de frameworks externos.
 * 3. Las dependencias siempre apuntan hacia adentro (Hexagonal / Clean Architecture).
 */
@AnalyzeClasses(
    packages = "com.curso.hexagonal",
    importOptions = {ImportOption.DoNotIncludeTests.class}
)
public class HexagonalArchitectureTest {

    @ArchTest
    public static final ArchRule domainMustNotDependOnSpring =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..")
            .because("El Dominio debe ser completamente agnóstico del framework Spring.");

    @ArchTest
    public static final ArchRule domainMustNotDependOnJpa =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..")
            .because("El Dominio no debe acoplarse a tecnologías o anotaciones de persistencia.");

    @ArchTest
    public static final ArchRule domainMustNotDependOnApplicationOrInfrastructure =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..application..",
                "..infrastructure..",
                "..bootloader.."
            )
            .because("El Dominio está en el núcleo y no conoce las capas exteriores.");

    @ArchTest
    public static final ArchRule applicationMustNotDependOnInfrastructure =
        noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..")
            .because("La Capa de Aplicación interactúa mediante Puertos, nunca llamando a Adaptadores de Infraestructura directamente.");

    @ArchTest
    public static final ArchRule applicationMustNotDependOnSpring =
        noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..")
            .because("Los Casos de Uso y Servicios de Aplicación deben mantenerse desacoplados de Spring.");

    @ArchTest
    public static final ArchRule primaryAdaptersMustOnlyAccessInboundPorts =
        classes().that().resideInAPackage("..infrastructure.adapters.in..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "..infrastructure.adapters.in..",
                "..application.ports.in..",
                "..application.dto..",
                "..domain.exceptions..",
                "..domain.valueobjects..",
                "java..",
                "org.springframework..",
                "jakarta..",
                "io.swagger.."
            )
            .because("Los adaptadores primarios (REST) solo pueden comunicarse con el hexágono a través de Puertos de Entrada.");
}
