package dev.orion.bella.adapter.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.orion.bella.adapter.out.ai.InMemorySkillActivation;
import dev.orion.bella.application.ChatService;
import dev.orion.bella.domain.model.Classification;
import dev.orion.bella.domain.model.Intention;
import dev.orion.bella.domain.model.RagQuery;
import dev.orion.bella.domain.model.RagResponse;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.port.in.ChatUseCase;
import dev.orion.bella.domain.port.out.AdministrativeAssistant;
import dev.orion.bella.domain.port.out.EmbeddingRepository;
import dev.orion.bella.domain.port.out.QuestionRouter;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.TeacherAssistant;

/**
 * Unit tests for {@link ApplicationBeans}.
 *
 * <p>Verifies that the CDI wiring class produces a working {@link ChatUseCase}
 * backed by a plain {@link ChatService}, without booting a CDI container.
 *
 * @author Rodrigo Prestes Machado
 */
@ExtendWith(MockitoExtension.class)
class ApplicationBeansTest {

    /**
     * Driven port mocked to isolate the wiring under test.
     */
    @Mock
    private Repository chatRepository;

    /**
     * Driven port mocked to isolate the wiring under test.
     */
    @Mock
    private EmbeddingRepository embeddingRepository;

    /**
     * Driven port mocked to isolate the wiring under test.
     */
    @Mock
    private TeacherAssistant teacherAssistant;

    /**
     * Administrative assistant mocked so wiring can build the assistant router.
     */
    @Mock
    private AdministrativeAssistant administrativeAssistant;

    /**
     * Router mocked so the chat use case can classify the test message.
     */
    @Mock
    private QuestionRouter questionRouter;

    /**
     * Wiring class under test.
     */
    private ApplicationBeans applicationBeans;

    /**
     * Wires the beans class with mocked ports before each test.
     */
    @BeforeEach
    void setUp() {
        applicationBeans = new ApplicationBeans();
        applicationBeans.chatRepository = chatRepository;
        applicationBeans.embeddingRepository = embeddingRepository;
        applicationBeans.teacherAssistant = teacherAssistant;
        applicationBeans.administrativeAssistant = administrativeAssistant;
        applicationBeans.questionRouter = questionRouter;
        applicationBeans.skillActivation = new InMemorySkillActivation();
    }

    /**
     * Ensures the produced use case is a plain, framework-free {@link ChatService}
     * wired with the injected ports.
     */
    @Test
    void chatUseCase_producesChatServiceWiredWithInjectedPorts() {
        when(questionRouter.classify("oi")).thenReturn(new Classification(Intention.DISCIPLINE, ""));
        when(chatRepository.findLastByPhone("5511999999999")).thenReturn(Optional.empty());
        when(embeddingRepository.searchChunks(org.mockito.ArgumentMatchers.any(RagQuery.class)))
                .thenReturn(new RagResponse("oi", List.of(), 0.0));
        when(teacherAssistant.answer(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(ReplyStream.of("resposta"));

        ChatUseCase chatUseCase = applicationBeans.chatUseCase();

        assertInstanceOf(ChatService.class, chatUseCase);
        List<String> chunks = chatUseCase.chat("5511999999999", "oi").collectChunks();
        assertEquals(List.of("resposta"), chunks);
    }

}
