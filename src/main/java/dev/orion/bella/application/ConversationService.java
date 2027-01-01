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
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.Message;
import dev.orion.bella.domain.model.MessageSource;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.ReplySubscriber;
import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.model.UserMessage;
import dev.orion.bella.domain.port.in.ConversationUseCase;
import dev.orion.bella.domain.port.in.RoutedAnswer;
import dev.orion.bella.domain.port.in.RouterUseCase;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.SkillActivation;

/**
 * Application service that orchestrates the authenticated web conversation flow:
 * explicit, user-created conversations (as opposed to the WhatsApp channel's
 * inactivity-based chats, see {@link ChatService}), each with memory isolated by
 * conversation id.
 *
 * <p>Framework-agnostic (plain Java), wired by
 * {@code dev.orion.bella.adapter.config.ApplicationBeans}.
 *
 * @author Rodrigo Prestes Machado
 */
public class ConversationService implements ConversationUseCase {

    /** Repository used to load and store conversations. */
    private final Repository repository;

    /** Chooses the teacher or the administrative agent and retrieves the matching corpus. */
    private final RouterUseCase routerUseCase;

    /** Remembers whether the skill took part in the reply, until it is saved. */
    private final SkillActivation skillActivation;

    private static final Logger LOG = Logger.getLogger(ConversationService.class.getName());

    /**
     * Creates the conversation service with its driven ports.
     *
     * @param repository      port used to persist conversations
     * @param routerUseCase   routes the message and retrieves the matching corpus
     * @param skillActivation port that reports whether the skill took part in this reply
     */
    public ConversationService(Repository repository, RouterUseCase routerUseCase, SkillActivation skillActivation) {
        this.repository = repository;
        this.routerUseCase = routerUseCase;
        this.skillActivation = skillActivation;
    }

    @Override
    public Chat createConversation(User user, String title) {
        Chat chat = Chat.start(user);
        chat.setTitle(title);
        repository.save(chat);
        return chat;
    }

    @Override
    public List<Chat> listConversations(String orionUserHash) {
        return repository.findAllByOrionUserHash(orionUserHash);
    }

    @Override
    public Optional<Chat> getConversation(String conversationId) {
        return repository.findConversationById(conversationId);
    }

    @Override
    public Chat getOwnedConversation(String conversationId, String orionUserHash) {
        return ownedConversation(conversationId, orionUserHash);
    }

    @Override
    public Chat renameConversation(String conversationId, String orionUserHash, String title) {
        Chat chat = ownedConversation(conversationId, orionUserHash);
        chat.setTitle(title);
        repository.save(chat);
        return chat;
    }

    @Override
    public void deleteConversation(String conversationId, String orionUserHash) {
        ownedConversation(conversationId, orionUserHash);
        repository.deleteConversation(conversationId);
    }

    @Override
    public ReplyStream chat(User user, String conversationId, String prompt) {
        return chat(user, conversationId, prompt, null, null, MessageSource.WEB);
    }

    @Override
    public ReplyStream chat(User user, String conversationId, String prompt,
            String workspaceContext, String activeFile) {
        return chat(user, conversationId, prompt, workspaceContext, activeFile, MessageSource.WEB);
    }

    @Override
    public ReplyStream chat(User user, String conversationId, String prompt,
            String workspaceContext, String activeFile, MessageSource source) {
        Chat chat = ownedConversation(conversationId, user.getOrionUserHash());

        UserMessage userMessage = new UserMessage();
        userMessage.setUser(user);
        userMessage.setMessage(prompt);
        userMessage.setTimestamp(new Date());
        userMessage.setSource(source == null ? MessageSource.WEB : source);
        chat.addMessage(userMessage);
        repository.save(chat);

        StringBuilder buffer = new StringBuilder();
        RoutedAnswer routed = routerUseCase.answer(conversationId, prompt, workspaceContext, activeFile);

        return subscriber -> routed.getChunks().subscribe(new ReplySubscriber() {
            @Override
            public void onChunk(String chunk) {
                buffer.append(chunk == null ? "" : chunk);
                subscriber.onChunk(chunk);
            }

            @Override
            public void onComplete() {
                saveReply(chat, buffer, routed, conversationId);
                subscriber.onComplete();
            }

            @Override
            public void onError(Throwable error) {
                skillActivation.consume(conversationId);
                subscriber.onError(error);
            }
        });
    }

    @Override
    public void markAgentMessageCopied(String conversationId, String orionUserHash, int sequence) {
        Chat chat = ownedConversation(conversationId, orionUserHash);
        List<Message> messages = chat.getMessages();
        if (sequence < 0 || sequence >= messages.size()) {
            throw new NoSuchElementException("Mensagem não encontrada: " + sequence);
        }
        Message message = messages.get(sequence);
        if (!(message instanceof AgentMessage agentMessage)) {
            throw new IllegalArgumentException("Somente respostas do agente podem ser marcadas como copiadas");
        }
        agentMessage.setCopied(true);
        repository.save(chat);
    }

    @Override
    public void markAgentMessageLiked(String conversationId, String orionUserHash, int sequence) {
        Chat chat = ownedConversation(conversationId, orionUserHash);
        List<Message> messages = chat.getMessages();
        if (sequence < 0 || sequence >= messages.size()) {
            throw new NoSuchElementException("Mensagem não encontrada: " + sequence);
        }
        Message message = messages.get(sequence);
        if (!(message instanceof AgentMessage agentMessage)) {
            throw new IllegalArgumentException("Somente respostas do agente podem ser curtidas");
        }
        agentMessage.setLiked(true);
        repository.save(chat);
    }

    @Override
    public void setAgentMessageLiked(String conversationId, String orionUserHash, int sequence, boolean liked) {
        Chat chat = ownedConversation(conversationId, orionUserHash);
        List<Message> messages = chat.getMessages();
        if (sequence < 0 || sequence >= messages.size()) {
            throw new NoSuchElementException("Mensagem não encontrada: " + sequence);
        }
        Message message = messages.get(sequence);
        if (!(message instanceof AgentMessage agentMessage)) {
            throw new IllegalArgumentException("Somente respostas do agente podem ser curtidas");
        }
        agentMessage.setLiked(liked);
        repository.save(chat);
    }

    /**
     * Stores the assistant reply after the stream finishes. Persistence runs on a
     * worker thread because Hibernate transactions cannot start on the reactive
     * pipeline. A save failure is logged and does not replace the reply already sent.
     *
     * @param chat           conversation that already contains the student message
     * @param buffer         assistant text collected from the stream
     * @param routed         assistant that produced the reply
     * @param conversationId conversation id used to read the skill flag
     */
    private void saveReply(Chat chat, StringBuilder buffer, RoutedAnswer routed, String conversationId) {
        AgentMessage agentMessage = new AgentMessage();
        agentMessage.setMessage(buffer.toString());
        agentMessage.setTimestamp(new Date());
        agentMessage.setAgent(routed.getAgent());
        agentMessage.setCopied(false);
        agentMessage.setLiked(false);
        agentMessage.setSkillActivated(skillUsed(conversationId, routed.getAgent()));
        chat.addMessage(agentMessage);
        try {
            repository.save(chat);
        } catch (RuntimeException exception) {
            LOG.log(Level.WARNING, "Could not save the assistant reply", exception);
        }
    }

    /**
     * Returns whether this reply activated a skill or continued under one still
     * in the teacher conversation memory.
     *
     * @param conversationId conversation id used to read the skill flag
     * @param agent          assistant that produced the reply
     * @return {@code true} when the skill took part in this reply
     */
    private boolean skillUsed(String conversationId, AgentKind agent) {
        boolean activatedThisTurn = skillActivation.consume(conversationId);
        boolean skillInContext = agent == AgentKind.DISCIPLINE
                && skillActivation.remainsInContext(conversationId);
        return activatedThisTurn || skillInContext;
    }

    /**
     * Loads the conversation and validates that it belongs to the given owner.
     *
     * @param conversationId the conversation id
     * @param orionUserHash  the Orion Users hash of the caller
     * @return the owned conversation
     * @throws NoSuchElementException if the conversation does not exist
     * @throws SecurityException      if the conversation belongs to a different owner
     */
    private Chat ownedConversation(String conversationId, String orionUserHash) {
        Chat chat = repository.findConversationById(conversationId)
                .orElseThrow(() -> new NoSuchElementException("Conversa não encontrada: " + conversationId));
        String owner = chat.getUser() != null ? chat.getUser().getOrionUserHash() : null;
        if (owner == null || !owner.equals(orionUserHash)) {
            throw new SecurityException("Acesso negado à conversa " + conversationId);
        }
        return chat;
    }

}
