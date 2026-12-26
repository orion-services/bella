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
 * Driven port for the programming tutor.
 *
 * @author Rodrigo Prestes Machado
 */
public interface TeacherAssistant {

    /**
     * Streams a teacher reply grounded in the conversation and optional RAG context.
     *
     * @param memoryId    conversation id used as assistant memory
     * @param currentDate today's date, so the model can resolve relative time references
     * @param context     passages retrieved from the discipline corpus
     * @param prompt      the student message
     * @param workspace   optional editor-project snapshot, empty when none was attached
     * @return the reply stream
     */
    ReplyStream answer(String memoryId, String currentDate, String context, String prompt, String workspace);
}
