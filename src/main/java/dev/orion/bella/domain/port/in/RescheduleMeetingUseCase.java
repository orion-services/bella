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
 * Moves a meeting Bella created onto a new valid slot, keeping the same event and Meet link.
 *
 * @author Rodrigo Prestes Machado
 */
public interface RescheduleMeetingUseCase {

    /**
     * Moves the event to the chosen start. The duration stays the configured one.
     *
     * @param eventId          id returned when the meeting was found or booked
     * @param newStartDateTime new local start ({@code yyyy-MM-dd'T'HH:mm}) in the configured time zone
     * @return the previous time, the new time, the time zone, the same Meet link and the same id,
     *         or a clear explanation when nothing changed
     */
    String reschedule(String eventId, String newStartDateTime);
}
