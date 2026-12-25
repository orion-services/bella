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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.junit.jupiter.api.Test;

import dev.orion.bella.application.AssistantRouter.PreviousTurn;
import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.Classification;
import dev.orion.bella.domain.model.Intention;
import dev.orion.bella.domain.model.Message;
import dev.orion.bella.domain.model.RagCorpus;
import dev.orion.bella.domain.model.RagQuery;
import dev.orion.bella.domain.model.RagResponse;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.model.UserMessage;
import dev.orion.bella.domain.port.out.AdministrativeAssistant;
import dev.orion.bella.domain.port.out.EmbeddingRepository;
import dev.orion.bella.domain.port.out.QuestionRouter;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.TeacherAssistant;

/**
 * Unit tests for follow-up routing in {@link AssistantRouter}.
 *
 * @author Rodrigo Prestes Machado
 */
class AssistantRouterTest {

    /**
     * Ensures the first message is classified as written, without a previous turn.
     */
    @Test
    void classifierInput_returnsPrompt_whenThereIsNoPreviousTurn() {
        UserMessage only = userMessage("quero saber as disciplinas do primeiro semestre");
        assertNull(AssistantRouter.previousTurn(List.of(only)));
        assertEquals("oi", AssistantRouter.classifierInput(null, "oi"));
    }

    /**
     * Ensures a short follow-up is sent to the classifier with the previous administrative turn.
     */
    @Test
    void classifierInput_includesPreviousAdministrativeTurn() {
        List<Message> messages = followUpMessages("Lista do primeiro semestre.");
        PreviousTurn turn = AssistantRouter.previousTurn(messages);

        String input = AssistantRouter.classifierInput(turn, "e monta uma tabela");

        assertTrue(input.contains("Estudante: quero saber as disciplinas do primeiro semestre"));
        assertTrue(input.contains("Assistente (administrativo): Lista do primeiro semestre."));
        assertTrue(input.endsWith("Mensagem atual: e monta uma tabela"));
    }

    /**
     * Ensures only the opening of a long reply is shown to the classifier.
     */
    @Test
    void previousTurn_truncatesLongReply() {
        PreviousTurn turn = AssistantRouter.previousTurn(followUpMessages("a".repeat(500)));

        assertEquals(403, turn.replyExcerpt().length());
        assertTrue(turn.replyExcerpt().endsWith("..."));
    }

    /**
     * Ensures the vector search uses the rewritten query and the agent still sees the student message.
     */
    @Test
    void answer_searchesStandaloneQuery_andKeepsStudentMessage() {
        Chat chat = followUpChat("Nos trechos disponíveis aparecem Fundamentos da Computação.");
        RecordingRepository repository = new RecordingRepository();
        repository.save(chat);
        RecordingRouter router = new RecordingRouter(
                new Classification(Intention.COURSE, "tabela com as disciplinas do primeiro semestre do curso"));
        RecordingEmbeddings embeddings = new RecordingEmbeddings();
        RecordingAdministrative administrative = new RecordingAdministrative();

        new AssistantRouter(embeddings, new RecordingTeacher(), administrative, router, repository, 4, 0.6)
                .answer(chat.getId(), "e monta uma tabela");

        assertTrue(router.lastQuestion.contains("Mensagem atual: e monta uma tabela"));
        assertEquals(List.of(
                "tabela com as disciplinas do primeiro semestre do curso",
                "e monta uma tabela"), embeddings.queries);
        assertEquals(RagCorpus.COURSE, embeddings.lastQuery.getCorpus());
        assertEquals(List.of("e monta uma tabela"), administrative.prompts);
    }

    /**
     * Ensures a blank rewritten query searches the student message in the corpus of the label.
     */
    @Test
    void answer_searchesStudentMessage_whenQueryIsBlank() {
        RecordingRouter router = new RecordingRouter(new Classification(Intention.COURSE, ""));
        RecordingEmbeddings embeddings = new RecordingEmbeddings();
        RecordingAdministrative administrative = new RecordingAdministrative();

        new AssistantRouter(embeddings, new RecordingTeacher(), administrative, router,
                new RecordingRepository(), 4, 0.6)
                .answer("conversa", "qual o perfil do egresso?");

        assertEquals("qual o perfil do egresso?", router.lastQuestion);
        assertEquals("qual o perfil do egresso?", embeddings.lastQuery.getQuery());
        assertEquals(RagCorpus.COURSE, embeddings.lastQuery.getCorpus());
        assertEquals(List.of("qual o perfil do egresso?"), administrative.prompts);
    }

    /**
     * Ensures a follow-up classified as programming searches the discipline corpus with the new query.
     */
    @Test
    void answer_switchesCorpus_whenFollowUpChangesSubject() {
        Chat chat = followUpChat("A lista do primeiro semestre está na matriz.");
        RecordingRepository repository = new RecordingRepository();
        repository.save(chat);
        RecordingRouter router = new RecordingRouter(
                new Classification(Intention.DISCIPLINE, "como fazer um fetch em JavaScript"));
        RecordingEmbeddings embeddings = new RecordingEmbeddings();
        RecordingTeacher teacher = new RecordingTeacher();

        new AssistantRouter(embeddings, teacher, new RecordingAdministrative(), router, repository, 4, 0.6)
                .answer(chat.getId(), "agora me explica o fetch");

        assertEquals(List.of("como fazer um fetch em JavaScript", "agora me explica o fetch"), embeddings.queries);
        assertEquals(RagCorpus.DISCIPLINE, embeddings.lastQuery.getCorpus());
        assertEquals(List.of("agora me explica o fetch"), teacher.prompts);
        assertEquals(List.of(""), teacher.workspaces);
    }

    /**
     * Ensures a project snapshot reaches the teacher and stays out of the classifier input.
     */
    @Test
    void answer_forwardsWorkspace_toTeacherOnly() {
        RecordingRouter router = new RecordingRouter(new Classification(Intention.DISCIPLINE, "fetch"));
        RecordingTeacher teacher = new RecordingTeacher();
        RecordingAdministrative administrative = new RecordingAdministrative();

        new AssistantRouter(new RecordingEmbeddings(), teacher, administrative, router,
                new RecordingRepository(), 4, 0.6)
                .answer("conversa", "o fetch está certo?", "arquivo: app.js\nfetch('/x')", "app.js");

        assertEquals("o fetch está certo?", router.lastQuestion);
        assertEquals(List.of("o fetch está certo?"), teacher.prompts);
        assertEquals(1, teacher.workspaces.size());
        assertTrue(teacher.workspaces.get(0).contains("Arquivo ativo: app.js"));
        assertTrue(teacher.workspaces.get(0).contains("fetch('/x')"));
        assertTrue(administrative.prompts.isEmpty());
    }

    /**
     * Ensures an administrative turn ignores the project snapshot.
     */
    @Test
    void answer_doesNotForwardWorkspace_toAdministrativeAgent() {
        RecordingRouter router = new RecordingRouter(new Classification(Intention.COURSE, "ementa"));
        RecordingTeacher teacher = new RecordingTeacher();
        RecordingAdministrative administrative = new RecordingAdministrative();

        new AssistantRouter(new RecordingEmbeddings(), teacher, administrative, router,
                new RecordingRepository(), 4, 0.6)
                .answer("conversa", "qual a ementa?", "arquivo: app.js", "app.js");

        assertEquals(List.of("qual a ementa?"), administrative.prompts);
        assertTrue(teacher.prompts.isEmpty());
    }

    /**
     * Ensures a rewritten query and the student message contribute unique passages.
     */
    @Test
    void merge_interleavesUniquePassagesFromBothSearches() {
        RagResponse rewritten = new RagResponse("reescrita", List.of("anexo tcc", "perfil do curso"), 0.8);
        RagResponse original = new RagResponse("original", List.of("disciplinas do 3 semestre", "perfil do curso"), 0.9);

        RagResponse merged = AssistantRouter.merge(rewritten, original, 4);

        assertEquals(List.of("anexo tcc", "disciplinas do 3 semestre", "perfil do curso"), merged.getContexts());
        assertEquals(0.9, merged.getScore());
    }

    private static Chat followUpChat(String reply) {
        User user = new User();
        user.setPhoneNumber("5511999999999");
        Chat chat = Chat.start(user);
        for (Message message : followUpMessages(reply)) {
            chat.addMessage(message);
        }
        return chat;
    }

    private static List<Message> followUpMessages(String reply) {
        AgentMessage agentMessage = new AgentMessage();
        agentMessage.setAgent(AgentKind.ADMINISTRATIVE);
        agentMessage.setMessage(reply);
        return List.of(
                userMessage("quero saber as disciplinas do primeiro semestre"),
                agentMessage,
                userMessage("e monta uma tabela"));
    }

    private static UserMessage userMessage(String text) {
        UserMessage message = new UserMessage();
        message.setMessage(text);
        return message;
    }

    /**
     * Repository that stores chats by id.
     */
    private static final class RecordingRepository implements Repository {

        private final ConcurrentMap<String, Chat> chats = new ConcurrentHashMap<>();

        @Override
        public Optional<Chat> findLastByPhone(String phoneNumber) {
            return Optional.empty();
        }

        @Override
        public void save(Chat chat) {
            chats.put(chat.getId(), chat);
        }

        @Override
        public Optional<Chat> findConversationById(String id) {
            return Optional.ofNullable(chats.get(id));
        }

        @Override
        public List<Chat> findAllByOrionUserHash(String orionUserHash) {
            return List.of();
        }

        @Override
        public void deleteConversation(String id) {
            chats.remove(id);
        }
    }

    /**
     * Router that records the classifier input and returns a fixed classification.
     */
    private static final class RecordingRouter implements QuestionRouter {

        private final Classification classification;

        private String lastQuestion;

        private RecordingRouter(Classification classification) {
            this.classification = classification;
        }

        @Override
        public Classification classify(String question) {
            lastQuestion = question;
            return classification;
        }
    }

    /**
     * Embedding repository that records the query.
     */
    private static final class RecordingEmbeddings implements EmbeddingRepository {

        private RagQuery lastQuery;
        private final List<String> queries = new ArrayList<>();

        @Override
        public RagResponse searchChunks(RagQuery query) {
            lastQuery = query;
            queries.add(query.getQuery());
            return new RagResponse(query.getQuery(), List.of("trecho"), 1.0);
        }
    }

    /**
     * Administrative agent that records the student message it receives.
     */
    private static final class RecordingAdministrative implements AdministrativeAssistant {

        private final List<String> prompts = new ArrayList<>();

        @Override
        public ReplyStream answer(String memoryId, String currentDate, String context, String prompt) {
            prompts.add(prompt);
            return ReplyStream.of("ok");
        }
    }

    /**
     * Teacher assistant that records the student message and the project snapshot.
     */
    private static final class RecordingTeacher implements TeacherAssistant {

        private final List<String> prompts = new ArrayList<>();
        private final List<String> workspaces = new ArrayList<>();

        @Override
        public ReplyStream answer(String memoryId, String currentDate, String context, String prompt,
                String workspace) {
            prompts.add(prompt);
            workspaces.add(workspace);
            return ReplyStream.of("ok");
        }
    }
}
