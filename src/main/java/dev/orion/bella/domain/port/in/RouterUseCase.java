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
package dev.orion.bella.domain.port.in;

/**
 * Driving port that answers a student message by choosing the teacher or the
 * administrative agent and grounding the reply in the matching RAG corpus.
 *
 * @author Rodrigo Prestes Machado
 */
public interface RouterUseCase {

    /**
     * Classifies the prompt, retrieves context from the corresponding corpus
     * and streams the chosen assistant's reply.
     *
     * @param memoryId conversation id shared by both assistants
     * @param prompt   the student message
     * @return the chosen agent and a stream that emits the response as plain text chunks
     */
    RoutedAnswer answer(String memoryId, String prompt);

    /**
     * Classifies the prompt, retrieves context and streams the reply. When a
     * project snapshot is present, it is given only to the teacher agent.
     *
     * @param memoryId          conversation id shared by both assistants
     * @param prompt            the student message
     * @param workspaceContext  optional project snapshot from the editor
     * @param activeFile        optional path of the file the student is editing
     * @return the chosen agent and a stream that emits the response as plain text chunks
     */
    default RoutedAnswer answer(String memoryId, String prompt, String workspaceContext, String activeFile) {
        return answer(memoryId, prompt);
    }
}
