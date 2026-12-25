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

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.Classification;
import dev.orion.bella.domain.model.Intention;
import dev.orion.bella.domain.model.Message;
import dev.orion.bella.domain.model.RagQuery;
import dev.orion.bella.domain.model.RagResponse;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.ReplySubscriber;
import dev.orion.bella.domain.model.UserMessage;
import dev.orion.bella.domain.port.in.RoutedAnswer;
import dev.orion.bella.domain.port.in.RouterUseCase;
import dev.orion.bella.domain.port.out.AdministrativeAssistant;
import dev.orion.bella.domain.port.out.AssistantRejectedException;
import dev.orion.bella.domain.port.out.EmbeddingRepository;
import dev.orion.bella.domain.port.out.QuestionRouter;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.TeacherAssistant;

/**
 * Picks the teacher or the administrative agent and retrieves context only from that corpus.
 *
 * <p>Both agents are called with the same memory id, so a follow-up stays in
 * the conversation the student already has. Classification and retrieval see the
 * previous turn, because a short follow-up such as "e monta uma tabela" is not
 * a question on its own. The agent still receives the student's message as written.
 *
 * @author Rodrigo Prestes Machado
 */
public class AssistantRouter implements RouterUseCase {

    private static final String DEFAULT_CONTEXT = "";

    private static final ZoneId BRAZIL_ZONE = ZoneId.of("America/Sao_Paulo");

    private static final DateTimeFormatter CURRENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", new Locale("pt", "BR"));

    /** Maximum length of the previous reply included in the classifier input. */
    private static final int REPLY_EXCERPT_LIMIT = 400;

    /**
     * Reply returned when the input guardrail rejects the student message.
     */
    static final String BLOCKED_REPLY = "Desculpe, não posso atender essa mensagem. "
            + "Posso ajudar com programação da disciplina ou com informações do curso.";

    private final EmbeddingRepository embeddingRepository;
    private final TeacherAssistant teacherAssistant;
    private final AdministrativeAssistant administrativeAssistant;
    private final QuestionRouter questionRouter;
    private final Repository repository;
    private final int maxResults;
    private final double minScore;

    /**
     * Creates the router with the retrieval and assistant collaborators.
     *
     * @param embeddingRepository     port for vector-similarity search
     * @param teacherAssistant        assistant for programming questions
     * @param administrativeAssistant assistant for administrative course questions
     * @param questionRouter          classifier that chooses the assistant and the search text
     * @param repository              port used to read the previous turn of this conversation
     * @param maxResults              number of context chunks retrieved per message
     * @param minScore                minimum similarity score required for a chunk
     */
    public AssistantRouter(EmbeddingRepository embeddingRepository, TeacherAssistant teacherAssistant,
            AdministrativeAssistant administrativeAssistant, QuestionRouter questionRouter, Repository repository,
            int maxResults, double minScore) {
        this.embeddingRepository = embeddingRepository;
        this.teacherAssistant = teacherAssistant;
        this.administrativeAssistant = administrativeAssistant;
        this.questionRouter = questionRouter;
        this.repository = repository;
        this.maxResults = maxResults;
        this.minScore = minScore;
    }

    /**
     * The previous student question and a short excerpt of the reply that followed it.
     *
     * @param studentMessage the previous student message
     * @param replyExcerpt   a single-line excerpt of the previous reply, possibly empty
     * @param agent          which assistant wrote that reply, or {@code null} when it was not recorded
     */
    record PreviousTurn(String studentMessage, String replyExcerpt, AgentKind agent) {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public RoutedAnswer answer(String memoryId, String prompt) {
        return answer(memoryId, prompt, null, null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public RoutedAnswer answer(String memoryId, String prompt, String workspaceContext, String activeFile) {
        Classification classification = questionRouter.classify(classifierInput(loadPreviousTurn(memoryId), prompt));
        if (classification == null) {
            classification = new Classification(Intention.DISCIPLINE, "");
        }
        String searchText = classification.getSearchQuery().isBlank() ? prompt : classification.getSearchQuery();
        RagResponse ragResponse = search(searchText, prompt, classification.getIntention().corpus());
        String context = ragResponse.getContexts().isEmpty()
                ? DEFAULT_CONTEXT : String.join("\n\n", ragResponse.getContexts());
        String currentDate = currentDate();
        String workspace = WorkspaceContext.format(workspaceContext, activeFile);

        if (classification.getIntention() == Intention.COURSE) {
            return new RoutedAnswer(AgentKind.ADMINISTRATIVE,
                    guarded(() -> administrativeAssistant.answer(memoryId, currentDate, context, prompt)));
        }
        return new RoutedAnswer(AgentKind.DISCIPLINE,
                guarded(() -> teacherAssistant.answer(memoryId, currentDate, context, prompt, workspace)));
    }

    /**
     * Searches the rewritten query and, when it differs, the student message as written.
     * Follow-ups such as "e monta uma tabela" need the rewrite; a self-contained question
     * often ranks better in the student's own words.
     *
     * @param searchText rewritten standalone query
     * @param prompt     student message as written
     * @param corpus     corpus that matches the classified intent
     * @return merged unique passages from both searches
     */
    private RagResponse search(String searchText, String prompt, String corpus) {
        RagResponse rewritten = embeddingRepository.searchChunks(
                new RagQuery(searchText, maxResults, minScore, corpus));
        String originalText = prompt == null ? "" : prompt;
        if (sameQuery(searchText, originalText) || originalText.isBlank()) {
            return rewritten;
        }
        RagResponse original = embeddingRepository.searchChunks(
                new RagQuery(originalText, maxResults, minScore, corpus));
        return merge(rewritten, original, maxResults);
    }

    /**
     * Interleaves unique passages from the rewritten query and the original message.
     *
     * @param rewritten hits for the standalone query
     * @param original  hits for the student message
     * @param maxResults unique passages kept from each search
     * @return merged response, rewritten hits first at each rank
     */
    static RagResponse merge(RagResponse rewritten, RagResponse original, int maxResults) {
        List<String> rewrittenContexts = rewritten == null ? List.of() : rewritten.getContexts();
        List<String> originalContexts = original == null ? List.of() : original.getContexts();
        Set<String> seen = new LinkedHashSet<>();
        List<String> merged = new ArrayList<>();
        int limit = Math.max(maxResults, 0) * 2;
        int ranks = Math.max(rewrittenContexts.size(), originalContexts.size());
        for (int i = 0; i < ranks && merged.size() < limit; i++) {
            addUnique(merged, seen, i < rewrittenContexts.size() ? rewrittenContexts.get(i) : null, limit);
            addUnique(merged, seen, i < originalContexts.size() ? originalContexts.get(i) : null, limit);
        }
        double rewrittenScore = rewritten == null ? 0.0 : rewritten.getScore();
        double originalScore = original == null ? 0.0 : original.getScore();
        String query = rewritten == null ? "" : rewritten.getQuery();
        return new RagResponse(query, merged, Math.max(rewrittenScore, originalScore));
    }

    private static void addUnique(List<String> merged, Set<String> seen, String context, int limit) {
        if (context == null || merged.size() >= limit || !seen.add(context)) {
            return;
        }
        merged.add(context);
    }

    private static boolean sameQuery(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return left.trim().equalsIgnoreCase(right.trim());
    }

    /**
     * Loads the turn that preceded the message just saved for this conversation.
     *
     * @param memoryId conversation id shared by both assistants
     * @return the previous turn, or {@code null} when this is the first message
     */
    private PreviousTurn loadPreviousTurn(String memoryId) {
        if (memoryId == null || memoryId.isBlank()) {
            return null;
        }
        Optional<Chat> found = repository.findConversationById(memoryId);
        if (found == null || found.isEmpty()) {
            return null;
        }
        return previousTurn(found.get().getMessages());
    }

    /**
     * Finds the student question before the current one. The current message is
     * already the last user message in the list.
     *
     * @param messages the conversation, in chronological order, including the message being answered
     * @return the previous turn, or {@code null} when there is no earlier student message
     */
    static PreviousTurn previousTurn(List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return null;
        }
        int currentUser = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i) instanceof UserMessage) {
                currentUser = i;
                break;
            }
        }
        if (currentUser <= 0) {
            return null;
        }
        UserMessage previousUser = null;
        AgentMessage previousAgent = null;
        for (int i = currentUser - 1; i >= 0; i--) {
            Message message = messages.get(i);
            if (previousAgent == null && message instanceof AgentMessage agentMessage) {
                previousAgent = agentMessage;
            } else if (message instanceof UserMessage userMessage) {
                previousUser = userMessage;
                break;
            }
        }
        if (previousUser == null || previousUser.getMessage() == null || previousUser.getMessage().isBlank()) {
            return null;
        }
        String excerpt = previousAgent == null ? "" : excerpt(previousAgent.getMessage());
        AgentKind agent = previousAgent == null ? null : previousAgent.getAgent();
        return new PreviousTurn(oneLine(previousUser.getMessage()), excerpt, agent);
    }

    /**
     * Builds the classifier input. Without a previous turn this is the student
     * message unchanged, so a first question looks the same as it did before.
     *
     * @param turn   the previous turn, or {@code null}
     * @param prompt the student message being answered
     * @return the text sent to the classifier
     */
    static String classifierInput(PreviousTurn turn, String prompt) {
        if (turn == null) {
            return prompt;
        }
        StringBuilder builder = new StringBuilder();
        builder.append("Turno anterior:\nEstudante: ").append(turn.studentMessage());
        if (turn.replyExcerpt() != null && !turn.replyExcerpt().isBlank()) {
            builder.append("\nAssistente");
            if (turn.agent() != null) {
                builder.append(" (").append(agentLabel(turn.agent())).append(")");
            }
            builder.append(": ").append(turn.replyExcerpt());
        }
        builder.append("\nMensagem atual: ").append(prompt == null ? "" : prompt);
        return builder.toString();
    }

    /**
     * Today's date in Brazil's timezone, formatted in Brazilian Portuguese (e.g.
     * "quarta-feira, 09/12/2026"), so the agents can resolve relative time references.
     *
     * @return the formatted current date
     */
    private static String currentDate() {
        return LocalDate.now(BRAZIL_ZONE).format(CURRENT_DATE_FORMAT);
    }

    /**
     * Collapses a reply to one line and keeps only the opening excerpt.
     *
     * @param text the previous assistant reply
     * @return the excerpt, or an empty string when the reply is blank
     */
    private static String excerpt(String text) {
        String line = oneLine(text);
        if (line.length() <= REPLY_EXCERPT_LIMIT) {
            return line;
        }
        return line.substring(0, REPLY_EXCERPT_LIMIT).trim() + "...";
    }

    private static String oneLine(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }

    private static String agentLabel(AgentKind agent) {
        if (agent == AgentKind.ADMINISTRATIVE) {
            return "administrativo";
        }
        return "disciplina";
    }

    /**
     * Turns a rejected message into the fixed reply, whether the guardrail fails the stream
     * or throws before the stream starts. Other failures keep propagating.
     *
     * @param call invocation of an assistant
     * @return the assistant stream, or a single blocked reply when the input guardrail rejects it
     */
    private static ReplyStream guarded(Supplier<ReplyStream> call) {
        try {
            ReplyStream stream = call.get();
            return subscriber -> stream.subscribe(new ReplySubscriber() {
                @Override
                public void onChunk(String chunk) {
                    subscriber.onChunk(chunk);
                }

                @Override
                public void onComplete() {
                    subscriber.onComplete();
                }

                @Override
                public void onError(Throwable error) {
                    if (causedByRejection(error)) {
                        subscriber.onChunk(BLOCKED_REPLY);
                        subscriber.onComplete();
                    } else {
                        subscriber.onError(error);
                    }
                }
            });
        } catch (RuntimeException exception) {
            if (causedByRejection(exception)) {
                return ReplyStream.of(BLOCKED_REPLY);
            }
            throw exception;
        }
    }

    private static boolean causedByRejection(Throwable failure) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            if (current instanceof AssistantRejectedException) {
                return true;
            }
        }
        return false;
    }
}
