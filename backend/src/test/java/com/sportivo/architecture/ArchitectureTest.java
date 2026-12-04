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

    @ArchTest
    static final ArchRule layers = layeredArchitecture().consideringAllDependencies()
            .layer("Web").definedBy("..web..")
            // listeners and channels are application code of the notification module
            .layer("Application").definedBy("..application..", "..listener..", "..channel..")
            .layer("Domain").definedBy("..domain..")
            .layer("Persistence").definedBy("..persistence..")
            .whereLayer("Web").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Web", "Application")
            .whereLayer("Persistence").mayOnlyBeAccessedByLayers("Application");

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
