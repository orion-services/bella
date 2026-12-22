/*
 * Copyright 2026 Rodrigo Prestes Machado
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package dev.orion.bella.adapter.out.ai;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.orion.bella.domain.port.out.SkillActivation;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * {@link SkillActivation} that keeps the turn mark in memory and reads later
 * skill context from the Redis chat memory.
 *
 * <p>The turn mark is shared by the tool worker thread and the thread that saves
 * the agent reply. Request scope does not cross that worker thread, so the mark
 * lives in an application-scoped map keyed by conversation id. Continuation turns
 * look at {@link ChatMemoryStore}: a successful {@code activate_skill} result
 * still in the window means the skill was available for that reply.</p>
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class ChatMemorySkillActivation implements SkillActivation {

    /** Tool the model calls to load a skill into the conversation. */
    static final String ACTIVATE_SKILL = "activate_skill";

    private final ConcurrentMap<String, Boolean> activated = new ConcurrentHashMap<>();

    private final ChatMemoryStore chatMemoryStore;

    /**
     * Creates the production tracker backed by the Redis chat memory.
     *
     * @param chatMemoryStore store that holds the messages the model sees
     */
    @Inject
    public ChatMemorySkillActivation(ChatMemoryStore chatMemoryStore) {
        this.chatMemoryStore = chatMemoryStore;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void mark(String conversationId) {
        if (conversationId != null) {
            activated.put(conversationId, Boolean.TRUE);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean consume(String conversationId) {
        return activated.remove(conversationId) != null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean remainsInContext(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            return false;
        }
        try {
            List<ChatMessage> messages = chatMemoryStore.getMessages(conversationId);
            if (messages == null || messages.isEmpty()) {
                return false;
            }
            for (ChatMessage message : messages) {
                if (skillResultStillPresent(message)) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException exception) {
            Log.warn("Could not read skill context from chat memory", exception);
            return false;
        }
    }

    /**
     * Returns whether this memory message is a successful skill activation.
     *
     * @param message one message from the conversation window
     * @return {@code true} when the message is a successful {@code activate_skill} result
     */
    private static boolean skillResultStillPresent(ChatMessage message) {
        if (!(message instanceof ToolExecutionResultMessage toolResult)) {
            return false;
        }
        if (!ACTIVATE_SKILL.equals(toolResult.toolName())) {
            return false;
        }
        return !Boolean.TRUE.equals(toolResult.isError());
    }
}
