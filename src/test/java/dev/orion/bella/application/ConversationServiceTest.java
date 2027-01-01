package dev.orion.bella.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.MessageSource;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.model.UserMessage;
import dev.orion.bella.adapter.out.ai.InMemorySkillActivation;
import dev.orion.bella.domain.port.in.RoutedAnswer;
import dev.orion.bella.domain.port.in.RouterUseCase;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.SkillActivation;

/**
 * Unit tests for marking an agent reply as copied.
 *
 * @author Rodrigo Prestes Machado
 */
class ConversationServiceTest {

    private FakeRepository repository;
    private SkillActivation skillActivation;
    private ConversationService service;

    @BeforeEach
    void setUp() {
        repository = new FakeRepository();
        skillActivation = new InMemorySkillActivation();
        service = new ConversationService(repository, new UnusedRouter(), skillActivation);
    }

    /**
     * Ensures copying an agent reply sets the flag and keeps the reply text and agent.
     */
    @Test
    void markAgentMessageCopied_setsFlagAndKeepsReply() {
        Chat chat = ownedChat();

        service.markAgentMessageCopied(chat.getId(), "hash", 1);
        service.markAgentMessageCopied(chat.getId(), "hash", 1);

        Chat stored = repository.findConversationById(chat.getId()).orElseThrow();
        assertEquals("pergunta", stored.getMessages().get(0).getMessage());
        AgentMessage reply = (AgentMessage) stored.getMessages().get(1);
        assertTrue(reply.isCopied());
        assertEquals("resposta", reply.getMessage());
        assertEquals(AgentKind.ADMINISTRATIVE, reply.getAgent());
    }

    /**
     * Ensures a user message cannot be marked as copied.
     */
    @Test
    void markAgentMessageCopied_rejectsUserMessage() {
        Chat chat = ownedChat();

        assertThrows(IllegalArgumentException.class,
                () -> service.markAgentMessageCopied(chat.getId(), "hash", 0));
        assertTrue(repository.findConversationById(chat.getId()).orElseThrow()
                .getAgentMessages().stream().noneMatch(AgentMessage::isCopied));
    }

    /**
     * Ensures a missing sequence is rejected.
     */
    @Test
    void markAgentMessageCopied_rejectsUnknownSequence() {
        Chat chat = ownedChat();

        assertThrows(java.util.NoSuchElementException.class,
                () -> service.markAgentMessageCopied(chat.getId(), "hash", 5));
    }

    /**
     * Ensures another user cannot mark a reply in a conversation they do not own.
     */
    @Test
    void markAgentMessageCopied_rejectsOtherOwner() {
        Chat chat = ownedChat();

        assertThrows(SecurityException.class,
                () -> service.markAgentMessageCopied(chat.getId(), "outro", 1));
    }

    /**
     * Ensures liking an agent reply sets the flag and keeps the reply text and agent.
     */
    @Test
    void markAgentMessageLiked_setsFlagAndKeepsReply() {
        Chat chat = ownedChat();

        service.markAgentMessageLiked(chat.getId(), "hash", 1);
        service.markAgentMessageLiked(chat.getId(), "hash", 1);

        Chat stored = repository.findConversationById(chat.getId()).orElseThrow();
        assertEquals("pergunta", stored.getMessages().get(0).getMessage());
        AgentMessage reply = (AgentMessage) stored.getMessages().get(1);
        assertTrue(reply.isLiked());
        assertEquals("resposta", reply.getMessage());
        assertEquals(AgentKind.ADMINISTRATIVE, reply.getAgent());
    }

    /**
     * Ensures a like can be removed after it was saved.
     */
    @Test
    void setAgentMessageLiked_clearsFlag() {
        Chat chat = ownedChat();

        service.setAgentMessageLiked(chat.getId(), "hash", 1, true);
        service.setAgentMessageLiked(chat.getId(), "hash", 1, false);

        AgentMessage reply = (AgentMessage) repository.findConversationById(chat.getId()).orElseThrow()
                .getMessages().get(1);
        assertFalse(reply.isLiked());
    }

    /**
     * Ensures a user message cannot be marked as liked.
     */
    @Test
    void markAgentMessageLiked_rejectsUserMessage() {
        Chat chat = ownedChat();

        assertThrows(IllegalArgumentException.class,
                () -> service.markAgentMessageLiked(chat.getId(), "hash", 0));
        assertTrue(repository.findConversationById(chat.getId()).orElseThrow()
                .getAgentMessages().stream().noneMatch(AgentMessage::isLiked));
    }

    /**
     * Ensures a missing sequence is rejected when liking a message.
     */
    @Test
    void markAgentMessageLiked_rejectsUnknownSequence() {
        Chat chat = ownedChat();

        assertThrows(java.util.NoSuchElementException.class,
                () -> service.markAgentMessageLiked(chat.getId(), "hash", 5));
    }

    /**
     * Ensures another user cannot like a reply in a conversation they do not own.
     */
    @Test
    void markAgentMessageLiked_rejectsOtherOwner() {
        Chat chat = ownedChat();

        assertThrows(SecurityException.class,
                () -> service.markAgentMessageLiked(chat.getId(), "outro", 1));
    }

    /**
     * Ensures a web reply stays unmarked when the turn did not activate a skill.
     */
    @Test
    void chat_leavesSkillActivatedFalse_whenTheTurnDidNotMarkIt() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");

        service.chat(user, chat.getId(), "explica o fetch").collectChunks();

        AgentMessage reply = repository.findConversationById(chat.getId()).orElseThrow().getAgentMessages().get(0);
        assertFalse(reply.isSkillActivated());
        assertEquals("resposta", reply.getMessage());
    }

    /**
     * Ensures a skill marked for this conversation is stored on the saved web reply and then cleared.
     */
    @Test
    void chat_persistsSkillActivated_whenTheTurnMarkedIt() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");
        skillActivation.mark(chat.getId());

        service.chat(user, chat.getId(), "qual a resposta?").collectChunks();

        AgentMessage reply = repository.findConversationById(chat.getId()).orElseThrow().getAgentMessages().get(0);
        assertTrue(reply.isSkillActivated());
        assertFalse(skillActivation.consume(chat.getId()));
    }

    /**
     * Ensures a later teacher reply stays marked while the skill is still in context.
     */
    @Test
    void chat_persistsSkillActivated_whenTheSkillRemainsInContext() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");
        skillActivation.mark(chat.getId());

        service.chat(user, chat.getId(), "qual a resposta?").collectChunks();
        service.chat(user, chat.getId(), "e o próximo passo?").collectChunks();

        List<AgentMessage> replies = repository.findConversationById(chat.getId()).orElseThrow().getAgentMessages();
        assertTrue(replies.get(0).isSkillActivated());
        assertTrue(replies.get(1).isSkillActivated());
    }

    /**
     * Ensures an administrative reply stays unmarked even when the skill is still in memory.
     */
    @Test
    void chat_leavesSkillActivatedFalse_whenAdministrativeReplyFollowsSkillContext() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");
        skillActivation.mark(chat.getId());
        service.chat(user, chat.getId(), "qual a resposta?").collectChunks();

        service = new ConversationService(repository, new AdministrativeRouter(), skillActivation);
        service.chat(user, chat.getId(), "quando é a prova?").collectChunks();

        List<AgentMessage> replies = repository.findConversationById(chat.getId()).orElseThrow().getAgentMessages();
        assertTrue(replies.get(0).isSkillActivated());
        assertFalse(replies.get(1).isSkillActivated());
        assertEquals(AgentKind.ADMINISTRATIVE, replies.get(1).getAgent());
    }

    /**
     * Ensures the stored student message stays the typed prompt when a project snapshot is attached.
     */
    @Test
    void chat_persistsOnlyPrompt_whenWorkspaceIsAttached() {
        RecordingRouter router = new RecordingRouter();
        service = new ConversationService(repository, router, skillActivation);
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");

        service.chat(user, chat.getId(), "o fetch está certo?", "arquivo: app.js\nfetch('/x')", "app.js")
                .collectChunks();

        Chat stored = repository.findConversationById(chat.getId()).orElseThrow();
        assertEquals("o fetch está certo?", stored.getUserMessages().get(0).getMessage());
        assertEquals(MessageSource.WEB, stored.getUserMessages().get(0).getSource());
        assertEquals("o fetch está certo?", router.lastPrompt);
        assertEquals("arquivo: app.js\nfetch('/x')", router.lastWorkspace);
        assertEquals("app.js", router.lastActiveFile);
    }

    /**
     * Ensures a website prompt is stored with the {@code WEB} source.
     */
    @Test
    void chat_persistsWebSource_whenTheWebsiteSendsThePrompt() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");

        service.chat(user, chat.getId(), "explica o fetch").collectChunks();

        Chat stored = repository.findConversationById(chat.getId()).orElseThrow();
        assertEquals(MessageSource.WEB, stored.getUserMessages().get(0).getSource());
    }

    /**
     * Ensures a VS Code prompt is stored with the {@code VSCODE} source, even
     * when the student does not attach the open project.
     */
    @Test
    void chat_persistsVscodeSource_whenTheExtensionSendsThePrompt() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = service.createConversation(user, "titulo");

        service.chat(user, chat.getId(), "o fetch está certo?", null, null, MessageSource.VSCODE)
                .collectChunks();

        Chat stored = repository.findConversationById(chat.getId()).orElseThrow();
        assertEquals(MessageSource.VSCODE, stored.getUserMessages().get(0).getSource());
        assertEquals("o fetch está certo?", stored.getUserMessages().get(0).getMessage());
    }

    private Chat ownedChat() {
        User user = new User();
        user.setOrionUserHash("hash");
        Chat chat = Chat.start(user);

        UserMessage question = new UserMessage();
        question.setUser(user);
        question.setMessage("pergunta");
        question.setTimestamp(new Date());
        chat.addMessage(question);

        AgentMessage reply = new AgentMessage();
        reply.setMessage("resposta");
        reply.setAgent(AgentKind.ADMINISTRATIVE);
        reply.setTimestamp(new Date());
        chat.addMessage(reply);

        repository.save(chat);
        return chat;
    }

    private static final class UnusedRouter implements RouterUseCase {

        @Override
        public RoutedAnswer answer(String memoryId, String prompt) {
            return new RoutedAnswer(AgentKind.DISCIPLINE, ReplyStream.of("resposta"));
        }
    }

    private static final class AdministrativeRouter implements RouterUseCase {

        @Override
        public RoutedAnswer answer(String memoryId, String prompt) {
            return new RoutedAnswer(AgentKind.ADMINISTRATIVE, ReplyStream.of("resposta"));
        }
    }

    private static final class RecordingRouter implements RouterUseCase {

        private String lastPrompt;
        private String lastWorkspace;
        private String lastActiveFile;

        @Override
        public RoutedAnswer answer(String memoryId, String prompt) {
            return answer(memoryId, prompt, null, null);
        }

        @Override
        public RoutedAnswer answer(String memoryId, String prompt, String workspaceContext, String activeFile) {
            lastPrompt = prompt;
            lastWorkspace = workspaceContext;
            lastActiveFile = activeFile;
            return new RoutedAnswer(AgentKind.DISCIPLINE, ReplyStream.of("resposta"));
        }
    }

    private static final class FakeRepository implements Repository {

        private final ConcurrentMap<String, Chat> chatsById = new ConcurrentHashMap<>();

        @Override
        public Optional<Chat> findLastByPhone(String phoneNumber) {
            return Optional.empty();
        }

        @Override
        public void save(Chat chat) {
            chatsById.put(chat.getId(), chat);
        }

        @Override
        public Optional<Chat> findConversationById(String id) {
            return Optional.ofNullable(chatsById.get(id));
        }

        @Override
        public List<Chat> findAllByOrionUserHash(String orionUserHash) {
            return List.of();
        }

        @Override
        public void deleteConversation(String id) {
            chatsById.remove(id);
        }
    }
}
