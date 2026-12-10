package lms.system.file;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Luật tầng của context file; file độc lập với menu, cms, migration. */
@AnalyzeClasses(packages = "lms.system", importOptions = ImportOption.DoNotIncludeTests.class)
class FileArchitectureTest {

    @ArchTest
    static final ArchRule domainLaJavaThuan = noClasses()
            .that().resideInAPackage("..system.file.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "com.fasterxml..", "org.hibernate..", "software.amazon..",
                    "..file.application..", "..file.infrastructure..");

    @ArchTest
    static final ArchRule applicationKhongPhuThuocInfrastructure = noClasses()
            .that().resideInAPackage("..system.file.application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..file.infrastructure..", "jakarta..", "org.hibernate..", "software.amazon..",
                    "org.springframework.data..", "org.springframework.web..");

    @ArchTest
    static final ArchRule awsSdkChiOStorage = noClasses()
            .that().resideOutsideOfPackage("..file.infrastructure.storage..")
            .should().dependOnClassesThat().resideInAPackage("software.amazon..");

    @ArchTest
    static final ArchRule fileDocLap = noClasses()
            .that().resideInAPackage("..system.file..")
            .should().dependOnClassesThat().resideInAnyPackage("..system.menu..", "..system.cms..",
                    "..system.migration..");
}
