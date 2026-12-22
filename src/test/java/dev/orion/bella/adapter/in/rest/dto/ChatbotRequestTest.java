package dev.orion.bella.adapter.in.rest.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for the optional project snapshot fields on {@link ChatbotRequest}.
 *
 * @author Rodrigo Prestes Machado
 */
class ChatbotRequestTest {

    /**
     * Ensures a website request can omit the project snapshot.
     */
    @Test
    void websiteRequest_leavesWorkspaceEmpty() {
        ChatbotRequest request = new ChatbotRequest();
        request.conversationId = "conversa";
        request.prompt = "explica o fetch";

        assertEquals("explica o fetch", request.prompt);
        assertNull(request.workspaceContext);
        assertNull(request.activeFile);
    }

    /**
     * Ensures the VS Code extension can attach a project snapshot.
     */
    @Test
    void vscodeRequest_keepsWorkspaceSnapshot() {
        ChatbotRequest request = new ChatbotRequest();
        request.conversationId = "conversa";
        request.prompt = "o fetch está certo?";
        request.workspaceContext = "--- app.js ---\nfetch('/x')";
        request.activeFile = "app.js";

        assertEquals("--- app.js ---\nfetch('/x')", request.workspaceContext);
        assertEquals("app.js", request.activeFile);
    }

    /**
     * Ensures the website can declare that the prompt came from the browser.
     */
    @Test
    void websiteRequest_keepsWebSource() {
        ChatbotRequest request = new ChatbotRequest();
        request.conversationId = "conversa";
        request.prompt = "explica o fetch";
        request.source = "WEB";

        assertEquals("WEB", request.source);
    }

    /**
     * Ensures the VS Code extension can declare that the prompt came from the editor.
     */
    @Test
    void vscodeRequest_keepsVscodeSource() {
        ChatbotRequest request = new ChatbotRequest();
        request.conversationId = "conversa";
        request.prompt = "o fetch está certo?";
        request.source = "VSCODE";

        assertEquals("VSCODE", request.source);
    }
}
