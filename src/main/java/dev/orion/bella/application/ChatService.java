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
package dev.orion.bella.application;

import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.MessageSource;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.ReplySubscriber;
import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.model.UserMessage;
import dev.orion.bella.domain.port.in.ChatUseCase;
import dev.orion.bella.domain.port.in.RoutedAnswer;
import dev.orion.bella.domain.port.in.RouterUseCase;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.SkillActivation;

/**
 * Application service that orchestrates chat acceptance and RAG-grounded
 * assistant replies.
 *
 * <p>This class is deliberately framework-agnostic (plain Java) so it can be
 * unit tested without a CDI container. Its lifecycle and wiring are handled by
 * {@code dev.orion.bella.adapter.config.ApplicationBeans}.
 *
 * @author Rodrigo Prestes Machado
 */
public class ChatService implements ChatUseCase {

    /**
     * Repository used to load and store the last chat per user.
     */
    private final Repository chatRepository;

    /** Chooses the teacher or the administrative agent and retrieves the matching corpus. */
    private final RouterUseCase routerUseCase;

    /** Maximum idle time, in milliseconds, before a new chat session starts ({@code chat.inactivity-threshold-minutes}). */
    private final long inactivityThresholdMs;

    /** Remembers whether the skill took part in the reply, until it is saved. */
    private final SkillActivation skillActivation;

    private static final Logger LOG = Logger.getLogger(ChatService.class.getName());

    /**
     * Creates the chat service with its driven ports.
     *
     * @param chatRepository        port used to persist chats
     * @param routerUseCase         routes the message and retrieves the matching corpus
     * @param inactivityThresholdMs maximum idle time, in milliseconds, before a new chat session starts
     * @param skillActivation       port that reports whether the skill took part in this reply
     */
    public ChatService(Repository chatRepository, RouterUseCase routerUseCase, long inactivityThresholdMs,
            SkillActivation skillActivation) {
        this.chatRepository = chatRepository;
        this.routerUseCase = routerUseCase;
        this.inactivityThresholdMs = inactivityThresholdMs;
        this.skillActivation = skillActivation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReplyStream chat(String phoneNumber, String message) {
        User user = new User();
        user.setPhoneNumber(phoneNumber);

        UserMessage userMessage = new UserMessage();
        userMessage.setUser(user);
        userMessage.setMessage(message);
        userMessage.setTimestamp(new Date());
        userMessage.setSource(MessageSource.WHATSAPP);

        Chat lastChat = chatRepository.findLastByPhone(phoneNumber).orElse(null);
        Chat chat = Chat.accept(lastChat, userMessage, inactivityThresholdMs);
        chatRepository.save(chat);

        StringBuilder buffer = new StringBuilder();
        RoutedAnswer routed = routerUseCase.answer(chat.getId(), message);

        return subscriber -> routed.getChunks().subscribe(new ReplySubscriber() {
            @Override
            public void onChunk(String chunk) {
                buffer.append(chunk == null ? "" : chunk);
                subscriber.onChunk(chunk);
            }

            @Override
            public void onComplete() {
                saveReply(chat, buffer, routed);
                subscriber.onComplete();
            }

            @Override
            public void onError(Throwable error) {
                skillActivation.consume(chat.getId());
                subscriber.onError(error);
            }
        });
    }

    /**
     * Stores the assistant reply after the stream finishes. Persistence runs on a
     * worker thread because Hibernate transactions cannot start on the reactive
     * pipeline. A save failure is logged and does not replace the reply already sent.
     *
     * @param chat   conversation that already contains the student message
     * @param buffer assistant text collected from the stream
     * @param routed assistant that produced the reply
     */
    private void saveReply(Chat chat, StringBuilder buffer, RoutedAnswer routed) {
        AgentMessage agentMessage = new AgentMessage();
        agentMessage.setMessage(buffer.toString());
        agentMessage.setTimestamp(new Date());
        agentMessage.setAgent(routed.getAgent());
        agentMessage.setCopied(false);
        agentMessage.setLiked(false);
        agentMessage.setSkillActivated(skillUsed(chat.getId(), routed.getAgent()));
        chat.addMessage(agentMessage);
        try {
            chatRepository.save(chat);
        } catch (RuntimeException exception) {
            LOG.log(Level.WARNING, "Could not save the assistant reply", exception);
        }
    }

    /**
     * Returns whether this reply activated a skill or continued under one still
     * in the teacher conversation memory.
     *
     * @param conversationId chat id used to read the skill flag
     * @param agent          assistant that produced the reply
     * @return {@code true} when the skill took part in this reply
     */
    private boolean skillUsed(String conversationId, AgentKind agent) {
        boolean activatedThisTurn = skillActivation.consume(conversationId);
        boolean skillInContext = agent == AgentKind.DISCIPLINE
                && skillActivation.remainsInContext(conversationId);
        return activatedThisTurn || skillInContext;
    }

}
