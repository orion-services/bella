package dev.orion.bella.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.ws.rs.WebApplicationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.orion.bella.domain.port.in.ChatUseCase;

/**
 * Plain unit tests for {@link BellaResource}, without booting Quarkus.
 *
 * @author Rodrigo Prestes Machado
 */
@ExtendWith(MockitoExtension.class)
class AgentResourceUnitTest {

    /**
     * Driving port mocked to isolate the REST adapter under test.
     */
    @Mock
    private ChatUseCase chatUseCase;

    /**
     * Resource under test.
     */
    private BellaResource agentResource;

    /**
     * Wires the resource with the mocked use case before each test.
     */
    @BeforeEach
    void setUp() {
        agentResource = new BellaResource(chatUseCase);
    }

    /**
     * Ensures the resource forwards the form parameters to the use case and
     * streams back its response unchanged.
     */
    @Test
    void chat_isDisabled() {
        WebApplicationException error = org.junit.jupiter.api.Assertions.assertThrows(
                WebApplicationException.class,
                () -> agentResource.chat("5511999999999", "oi"));

        assertEquals(404, error.getResponse().getStatus());
        verify(chatUseCase, never()).chat("5511999999999", "oi");
    }

}
