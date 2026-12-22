package dev.orion.bella.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import dev.orion.bella.domain.model.MessageSource;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

/**
 * Unit tests for the chatbot {@code source} field accepted by
 * {@link ConversationResource}.
 *
 * @author Rodrigo Prestes Machado
 */
class ConversationResourceSourceTest {

    /**
     * Ensures an omitted source is treated as the website, so older clients keep working.
     */
    @Test
    void chatbotSource_defaultsToWeb_whenMissing() {
        assertEquals(MessageSource.WEB, ConversationResource.chatbotSource(null));
        assertEquals(MessageSource.WEB, ConversationResource.chatbotSource("  "));
    }

    /**
     * Ensures the website and the VS Code extension can declare their channel.
     */
    @Test
    void chatbotSource_acceptsWebAndVscode() {
        assertEquals(MessageSource.WEB, ConversationResource.chatbotSource("web"));
        assertEquals(MessageSource.VSCODE, ConversationResource.chatbotSource("VSCODE"));
    }

    /**
     * Ensures WhatsApp and unknown values are rejected on the authenticated chatbot endpoint.
     */
    @Test
    void chatbotSource_rejectsWhatsappAndUnknownValues() {
        WebApplicationException whatsapp = assertThrows(WebApplicationException.class,
                () -> ConversationResource.chatbotSource("WHATSAPP"));
        WebApplicationException unknown = assertThrows(WebApplicationException.class,
                () -> ConversationResource.chatbotSource("mobile"));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), whatsapp.getResponse().getStatus());
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), unknown.getResponse().getStatus());
    }
}
