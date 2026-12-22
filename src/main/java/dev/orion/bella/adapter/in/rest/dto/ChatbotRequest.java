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
package dev.orion.bella.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body used to send a prompt within an existing conversation.
 *
 * @author Rodrigo Prestes Machado
 */
public class ChatbotRequest {

    /** Identifier of the target conversation. */
    @NotBlank
    public String conversationId;

    /** Text prompt sent by the student. */
    @NotBlank
    public String prompt;

    /**
     * Optional snapshot of the open editor project, sent only when the student
     * attaches it with {@code \project}. Absent on the website.
     */
    public String workspaceContext;

    /** Optional path of the file the student is editing when the project is attached. */
    public String activeFile;

    /**
     * Channel that produced the prompt. {@code WEB} or {@code VSCODE}. Empty
     * values are treated as {@code WEB} so older clients keep working.
     */
    public String source;

}
