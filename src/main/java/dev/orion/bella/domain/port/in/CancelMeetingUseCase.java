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
 * Cancels a meeting Bella created, after the student has confirmed.
 *
 * @author Rodrigo Prestes Machado
 */
public interface CancelMeetingUseCase {

    /**
     * Cancels the event when {@code confirmedByUser} is true and the rules allow it.
     *
     * @param eventId         id returned when the meeting was found or booked
     * @param reason          optional reason, included in the confirmation; blank is allowed
     * @param confirmedByUser {@code true} only after the student explicitly agreed, having been told
     *                        the title and the time
     * @return confirmation of what was cancelled, or a clear explanation when it was not
     */
    String cancel(String eventId, String reason, boolean confirmedByUser);
}
