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
 * Thrown by a {@link CalendarPort} when a calendar operation could not be completed
 * because the provider was unreachable or rejected the call for a technical reason.
 *
 * @author Rodrigo Prestes Machado
 */
public class CalendarAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message only.
     *
     * @param message a human-readable description of the failure
     */
    public CalendarAccessException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message a human-readable description of the failure
     * @param cause   the underlying failure reported by the calendar provider
     */
    public CalendarAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
