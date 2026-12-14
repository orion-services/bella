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

import dev.orion.bella.domain.model.Classification;

/**
 * Driven port that decides whether a student message is about programming
 * or about the course as an institution, and which text should be searched.
 *
 * <p>The argument stays a single string. When the message continues a previous
 * turn, the caller folds that turn into the string before calling.</p>
 *
 * @author Rodrigo Prestes Machado
 */
public interface QuestionRouter {

    /**
     * Classifies the student message and, when needed, rewrites it into a
     * standalone search query.
     *
     * @param question the student message, possibly prefixed with the previous turn
     * @return the assistant to call and the text to embed; a blank query means
     *         the caller searches with the student message as written
     */
    Classification classify(String question);
}
