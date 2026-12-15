package cn.yanzhou.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "cn.yanzhou", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerDependencyTest {
  @ArchTest
  static final ArchRule domainIsFrameworkIndependent =
      classes()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("java..", "cn.yanzhou.domain..");

  @ArchTest
  static final ArchRule domainHasNoApplicationDependency =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..application..");

  @ArchTest
  static final ArchRule applicationHasNoAdapterDependency =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..infrastructure..", "..api..", "..config..", "..bootstrap..");

  @ArchTest
  static final ArchRule controllersNeverAccessPersistence =
      noClasses()
          .that()
          .resideInAPackage("..api.controller..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..infrastructure..",
              "..domain.port..",
              "..domain.service..",
              "org.springframework.jdbc..");

  @ArchTest
  static final ArchRule apiDependsOnApplicationContractsNotDomainServices =
      noClasses()
          .that()
          .resideInAPackage("..api.controller..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..domain.service..");


  @ArchTest
  static final ArchRule controllersUseApplicationInputPorts =
      noClasses()
          .that()
          .resideInAPackage("..api.controller..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..application.service..");

  @ArchTest
  static final ArchRule controllersDoNotExposeDomainModels =
      noClasses()
          .that()
          .resideInAPackage("..api.controller..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..domain.model..");

  @ArchTest
  static final ArchRule applicationPortsDoNotExposeDomainModels =
      noClasses()
          .that()
          .resideInAPackage("..application.port..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..domain.model..");

  @ArchTest
  static final ArchRule applicationDtosDoNotExposeDomainModels =
      noClasses()
          .that()
          .resideInAPackage("..application.dto..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..domain.model..");

  @ArchTest
  static final ArchRule infrastructureHasNoUseCaseDependency =
      noClasses()
          .that()
          .resideInAPackage("..infrastructure..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..application..", "..api..", "..bootstrap..");

  @ArchTest
  static final ArchRule jdbcLivesOnlyInPersistenceAdapters =
      noClasses()
          .that()
          .resideOutsideOfPackage("..infrastructure.persistence..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("org.springframework.jdbc..");
}
