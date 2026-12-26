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

/**
 * Thrown or emitted when an assistant refuses the student message, for example
 * because an input guardrail rejected it.
 *
 * @author Rodrigo Prestes Machado
 */
public class AssistantRejectedException extends RuntimeException {

    /**
     * Creates the rejection with the adapter failure that caused it.
     *
     * @param cause the original failure
     */
    public AssistantRejectedException(Throwable cause) {
        super(cause);
    }

    /**
     * Creates the rejection with a message.
     *
     * @param message the rejection reason
     */
    public AssistantRejectedException(String message) {
        super(message);
    }
}
