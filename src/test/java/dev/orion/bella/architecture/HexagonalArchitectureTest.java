package dev.orion.bella.architecture;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.Message;
import jakarta.persistence.Entity;
import jakarta.ws.rs.Path;

/**
 * Locks the hexagonal dependency rule: domain and application stay free of
 * adapters and frameworks, inbound adapters talk only to driving ports, and
 * outbound adapters implement driven ports.
 *
 * @author Rodrigo Prestes Machado
 */
@AnalyzeClasses(packages = "dev.orion.bella", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    private static final String[] FRAMEWORKS = {
            "jakarta..",
            "javax.persistence..",
            "io.quarkus..",
            "io.smallrye..",
            "io.quarkiverse..",
            "dev.langchain4j..",
            "com.fasterxml.jackson..",
            "tools.jackson..",
            "org.hibernate.."
    };

    @ArchTest
    static final ArchRule domainDoesNotDependOnOuterLayersOrFrameworks = noClasses()
            .that().resideInAPackage("dev.orion.bella.domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(concat(
                    new String[] { "dev.orion.bella.application..", "dev.orion.bella.adapter.." },
                    FRAMEWORKS));

    @ArchTest
    static final ArchRule applicationDoesNotDependOnAdaptersOrFrameworks = noClasses()
            .that().resideInAPackage("dev.orion.bella.application..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(concat(new String[] { "dev.orion.bella.adapter.." }, FRAMEWORKS));

    @ArchTest
    static final ArchRule inboundAdaptersDoNotDependOnOutboundAdapters = noClasses()
            .that().resideInAPackage("dev.orion.bella.adapter.in..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.adapter.out..");

    @ArchTest
    static final ArchRule inboundAdaptersDoNotDependOnApplication = noClasses()
            .that().resideInAPackage("dev.orion.bella.adapter.in..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.application..");

    @ArchTest
    static final ArchRule inboundAdaptersDoNotDependOnOutboundPorts = noClasses()
            .that().resideInAPackage("dev.orion.bella.adapter.in..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.domain.port.out..");

    @ArchTest
    static final ArchRule outboundAdaptersDoNotDependOnApplication = noClasses()
            .that().resideInAPackage("dev.orion.bella.adapter.out..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.application..");

    @ArchTest
    static final ArchRule outboundAdaptersDoNotDependOnInboundPorts = noClasses()
            .that().resideInAPackage("dev.orion.bella.adapter.out..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.domain.port.in..");

    @ArchTest
    static final ArchRule domainAndApplicationHaveNoFrameworkAnnotations = noClasses()
            .that().resideInAnyPackage("dev.orion.bella.domain..", "dev.orion.bella.application..")
            .should().beAnnotatedWith("jakarta.enterprise.context.ApplicationScoped")
            .orShould().beAnnotatedWith("jakarta.inject.Inject")
            .orShould().beAnnotatedWith("jakarta.inject.Singleton")
            .orShould().beAnnotatedWith("jakarta.ws.rs.Path")
            .orShould().beAnnotatedWith("jakarta.persistence.Entity")
            .orShould().beAnnotatedWith("jakarta.transaction.Transactional");

    @ArchTest
    static final ArchRule mutinyStaysInAdapters = noClasses()
            .that().resideOutsideOfPackage("dev.orion.bella.adapter..")
            .should().dependOnClassesThat()
            .resideInAPackage("io.smallrye.mutiny..");

    @ArchTest
    static final ArchRule applicationServicesImplementInboundPorts = classes()
            .that().resideInAPackage("dev.orion.bella.application..")
            .and().haveSimpleNameEndingWith("Service")
            .or().haveFullyQualifiedName("dev.orion.bella.application.AssistantRouter")
            .should().implement(resideInAPackage("dev.orion.bella.domain.port.in.."));

    @ArchTest
    static final ArchRule inboundUseCasesAreInterfaces = classes()
            .that().resideInAPackage("dev.orion.bella.domain.port.in..")
            .and().areTopLevelClasses()
            .and().haveSimpleNameEndingWith("UseCase")
            .or().haveSimpleName("IngestDocumentsPort")
            .or().haveSimpleName("RouterUseCase")
            .should().beInterfaces();

    @ArchTest
    static final ArchRule outboundPortsAreInterfaces = classes()
            .that().resideInAPackage("dev.orion.bella.domain.port.out..")
            .and().areTopLevelClasses()
            .and().areNotAssignableTo(RuntimeException.class)
            .should().beInterfaces();

    @ArchTest
    static final ArchRule restResourcesDoNotReturnDomainChatOrMessage = methods()
            .that().arePublic()
            .and().areDeclaredInClassesThat().resideInAPackage("dev.orion.bella.adapter.in.rest..")
            .and().areDeclaredInClassesThat().areAnnotatedWith(Path.class)
            .should(notReturnChatOrMessage());

    @ArchTest
    static final ArchRule persistenceTypesStayInPersistenceAdapter = noClasses()
            .that().resideOutsideOfPackage("dev.orion.bella.adapter.out.persistence..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("io.quarkus.hibernate.orm.panache..", "jakarta.persistence..");

    @ArchTest
    static final ArchRule jpaEntitiesStayInPersistenceAdapter = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("dev.orion.bella.adapter.out.persistence..");

    @ArchTest
    static final ArchRule langchain4jStaysInAdapters = noClasses()
            .that().resideOutsideOfPackage("dev.orion.bella.adapter..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.langchain4j..");

    @ArchTest
    static final ArchRule onlyCompositionRootInstantiatesApplicationServices = noClasses()
            .that().resideOutsideOfPackages(
                    "dev.orion.bella.adapter.config..",
                    "dev.orion.bella.application..")
            .should().callConstructorWhere(target(owner(resideInAPackage("dev.orion.bella.application.."))));

    @ArchTest
    static final ArchRule domainDependsOnlyOnDomainAndJava = noClasses()
            .that().resideInAPackage("dev.orion.bella.domain..")
            .should().dependOnClassesThat()
            .resideOutsideOfPackages("dev.orion.bella.domain..", "java..", "javax..");

    @ArchTest
    static final ArchRule applicationDependsOnlyOnDomainApplicationAndJava = noClasses()
            .that().resideInAPackage("dev.orion.bella.application..")
            .should().dependOnClassesThat()
            .resideOutsideOfPackages(
                    "dev.orion.bella.domain..",
                    "dev.orion.bella.application..",
                    "java..",
                    "javax..");

    @ArchTest
    static final ArchRule inboundPortsDoNotDependOnOutboundPorts = noClasses()
            .that().resideInAPackage("dev.orion.bella.domain.port.in..")
            .should().dependOnClassesThat()
            .resideInAPackage("dev.orion.bella.domain.port.out..");

    @ArchTest
    static final ArchRule restResourcesDoNotDependOnChatOrMessageEntities = noMethods()
            .that().arePublic()
            .and().areDeclaredInClassesThat().areAnnotatedWith(Path.class)
            .should().haveRawReturnType(Chat.class)
            .orShould().haveRawReturnType(Message.class);

    private static ArchCondition<JavaMethod> notReturnChatOrMessage() {
        return new ArchCondition<>("not return domain Chat or Message") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean returnsDomainModel = method.getReturnType().getAllInvolvedRawTypes().stream()
                        .map(JavaClass::getName)
                        .anyMatch(name -> name.equals(Chat.class.getName())
                                || name.equals(Message.class.getName())
                                || name.equals("dev.orion.bella.domain.model.UserMessage")
                                || name.equals("dev.orion.bella.domain.model.AgentMessage"));
                if (returnsDomainModel) {
                    events.add(SimpleConditionEvent.violated(method,
                            method.getFullName() + " returns a domain chat/message type"));
                }
            }
        };
    }

    private static String[] concat(String[] first, String[] second) {
        String[] all = new String[first.length + second.length];
        System.arraycopy(first, 0, all, 0, first.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }
}
