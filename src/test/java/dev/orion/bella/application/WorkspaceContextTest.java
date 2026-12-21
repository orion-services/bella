package dev.orion.bella.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link WorkspaceContext}.
 *
 * @author Rodrigo Prestes Machado
 */
class WorkspaceContextTest {

    /**
     * Ensures a missing snapshot stays empty so ordinary chat turns are unchanged.
     */
    @Test
    void format_returnsEmpty_whenSnapshotIsBlank() {
        assertEquals("", WorkspaceContext.format(null, "app.js"));
        assertEquals("", WorkspaceContext.format("  ", "app.js"));
    }

    /**
     * Ensures the active file is prepended to the snapshot.
     */
    @Test
    void format_includesActiveFile() {
        String formatted = WorkspaceContext.format("conteudo", "src/app.js");
        assertTrue(formatted.startsWith("Arquivo ativo: src/app.js"));
        assertTrue(formatted.contains("conteudo"));
    }

    /**
     * Ensures an oversized snapshot is truncated on the server.
     */
    @Test
    void format_truncatesOversizedSnapshot() {
        String formatted = WorkspaceContext.format("a".repeat(WorkspaceContext.MAX_CHARS + 10), null);
        assertTrue(formatted.endsWith("[snapshot truncado pelo servidor]"));
        assertTrue(formatted.length() < WorkspaceContext.MAX_CHARS + 80);
    }
}
