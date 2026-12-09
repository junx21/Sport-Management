package com.sportivo.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/** NFR-M2: the layer rules of Section 4.1.4, checked in every build. */
@AnalyzeClasses(packages = "com.sportivo", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    /**
     * IT-14 (Section 5.2.4): listeners, channels and technical adapters form a fourth
     * layer, Infrastructure, that may use Application and Persistence and that no other
     * layer may use.
     */
    @ArchTest
    static final ArchRule layers = layeredArchitecture().consideringAllDependencies()
            .layer("Web").definedBy("..web..")
            .layer("Application").definedBy("..application..")
            .layer("Domain").definedBy("..domain..")
            .layer("Persistence").definedBy("..persistence..")
            .layer("Infrastructure").definedBy("..listener..", "..channel..", "..infrastructure..")
            .whereLayer("Web").mayNotBeAccessedByAnyLayer()
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Web", "Application", "Infrastructure")
            .whereLayer("Persistence").mayOnlyBeAccessedByLayers("Application", "Infrastructure");

    @ArchTest
    static final ArchRule domainDoesNotKnowTheWeb = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..web..", "org.springframework.web..");

    @ArchTest
    static final ArchRule controllersDoNotUseRepositories = noClasses()
            .that().resideInAPackage("..web..")
            .should().dependOnClassesThat().resideInAPackage("..persistence..");

    @ArchTest
    static final ArchRule callUpDoesNotKnowNotifications = noClasses()
            .that().resideInAPackage("com.sportivo.callup..")
            .should().dependOnClassesThat().resideInAPackage("com.sportivo.notification..");

    @ArchTest
    static final ArchRule noCyclesBetweenModules = slices()
            .matching("com.sportivo.(*)..")
            .should().beFreeOfCycles();
}
