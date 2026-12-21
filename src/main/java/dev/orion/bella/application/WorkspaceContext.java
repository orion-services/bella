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

/**
 * Formats the optional editor-project snapshot sent by the VS Code extension.
 *
 * <p>The snapshot is used only for the current teacher turn. A blank snapshot
 * becomes an empty string so the website and ordinary VS Code messages stay
 * unchanged. Oversized snapshots are truncated on the server.
 *
 * @author Rodrigo Prestes Machado
 */
public final class WorkspaceContext {

    /** Maximum number of characters kept from a project snapshot. */
    static final int MAX_CHARS = 80_000;

    private WorkspaceContext() {
    }

    /**
     * Builds the teacher-facing project text from the optional snapshot.
     *
     * @param workspaceContext project files collected by the extension, or {@code null}
     * @param activeFile       path of the file the student is editing, or {@code null}
     * @return formatted snapshot, or an empty string when nothing was attached
     */
    public static String format(String workspaceContext, String activeFile) {
        if (workspaceContext == null || workspaceContext.isBlank()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        if (activeFile != null && !activeFile.isBlank()) {
            builder.append("Arquivo ativo: ").append(activeFile.trim()).append("\n\n");
        }
        String body = workspaceContext.trim();
        if (body.length() > MAX_CHARS) {
            body = body.substring(0, MAX_CHARS) + "\n\n[snapshot truncado pelo servidor]";
        }
        builder.append(body);
        return builder.toString();
    }
}
