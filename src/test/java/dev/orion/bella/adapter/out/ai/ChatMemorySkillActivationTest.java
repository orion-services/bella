package dev.orion.bella.adapter.out.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;

/**
 * Unit tests for reading skill context from chat memory.
 *
 * @author Rodrigo Prestes Machado
 */
class ChatMemorySkillActivationTest {

    private FakeChatMemoryStore memoryStore;
    private ChatMemorySkillActivation skillActivation;

    @BeforeEach
    void setUp() {
        memoryStore = new FakeChatMemoryStore();
        skillActivation = new ChatMemorySkillActivation(memoryStore);
    }

    /**
     * Ensures a successful activate_skill result still in memory counts as context.
     */
    @Test
    void remainsInContext_returnsTrue_whenActivateSkillResultIsPresent() {
        memoryStore.put("chat-1", List.of(
                UserMessage.from("preciso de um plano"),
                ToolExecutionResultMessage.from("1", "activate_skill", "instruções")));

        assertTrue(skillActivation.remainsInContext("chat-1"));
    }

    /**
     * Ensures another tool result does not count as skill context.
     */
    @Test
    void remainsInContext_returnsFalse_whenOnlyAnotherToolRan() {
        memoryStore.put("chat-1", List.of(
                ToolExecutionResultMessage.from("1", "listar_horarios", "sexta 15h")));

        assertFalse(skillActivation.remainsInContext("chat-1"));
    }

    /**
     * Ensures a failed skill activation does not count as context.
     */
    @Test
    void remainsInContext_returnsFalse_whenActivateSkillFailed() {
        ToolExecutionResultMessage failed = ToolExecutionResultMessage.builder()
                .id("1")
                .toolName("activate_skill")
                .text("There is no skill with name 'x'")
                .isError(true)
                .build();
        memoryStore.put("chat-1", List.of(failed));

        assertFalse(skillActivation.remainsInContext("chat-1"));
    }

    /**
     * Ensures an empty memory is not treated as skill context.
     */
    @Test
    void remainsInContext_returnsFalse_whenMemoryIsEmpty() {
        assertFalse(skillActivation.remainsInContext("chat-1"));
        assertFalse(skillActivation.remainsInContext(null));
    }

    /**
     * Ensures the turn mark is consumed once and does not depend on chat memory.
     */
    @Test
    void consume_returnsTheTurnMarkOnce() {
        skillActivation.mark("chat-1");

        assertTrue(skillActivation.consume("chat-1"));
        assertFalse(skillActivation.consume("chat-1"));
    }

    /**
     * In-memory chat memory used by the tracker under test.
     */
    private static final class FakeChatMemoryStore implements ChatMemoryStore {

        private final Map<Object, List<ChatMessage>> messages = new HashMap<>();

        void put(Object memoryId, List<ChatMessage> conversation) {
            messages.put(memoryId, new ArrayList<>(conversation));
        }

        @Override
        public List<ChatMessage> getMessages(Object memoryId) {
            return messages.getOrDefault(memoryId, List.of());
        }

        @Override
        public void updateMessages(Object memoryId, List<ChatMessage> conversation) {
            messages.put(memoryId, new ArrayList<>(conversation));
        }

        @Override
        public void deleteMessages(Object memoryId) {
            messages.remove(memoryId);
        }
    }
}
