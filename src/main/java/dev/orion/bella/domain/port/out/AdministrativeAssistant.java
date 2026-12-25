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
package dev.orion.bella.domain.port.out;

import dev.orion.bella.domain.model.ReplyStream;

/**
 * Driven port for the administrative course assistant.
 *
 * @author Rodrigo Prestes Machado
 */
public interface AdministrativeAssistant {

    /**
     * Streams a reply grounded in institutional documents and the professor's pages.
     *
     * @param memoryId    conversation id shared with the teacher assistant
     * @param currentDate today's date, so the model can resolve relative time references
     * @param context     passages retrieved from the course corpus
     * @param prompt      the student message
     * @return the reply stream
     */
    ReplyStream answer(String memoryId, String currentDate, String context, String prompt);
}
