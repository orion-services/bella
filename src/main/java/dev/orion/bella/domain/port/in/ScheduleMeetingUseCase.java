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
 * Creates an online meeting on the calendar after checking the slot is still free.
 *
 * <p>Never throws. Repeating the same title, start and attendees returns the meeting already
 * created instead of a second event. Every meeting requests a Google Meet link.
 *
 * @author Rodrigo Prestes Machado
 */
public interface ScheduleMeetingUseCase {

    /**
     * Books the chosen start time for the configured duration.
     *
     * @param startDateTime  local start ({@code yyyy-MM-dd'T'HH:mm}) in the configured time zone,
     *                       or an instant with an offset; must be a start previously offered
     * @param title          ignored; the event title is always "Horário de Atendimento ao Estudante"
     * @param attendeeEmails ignored. The invitation uses the account e-mail when the student
     *                       has one. WhatsApp without an account e-mail is identified by the phone
     *                       and sends no invitation. The phone, when present, is stored with the event
     * @param notes          subject the student chose to share; blank when they declined
     * @return confirmation with the date, time, time zone and Meet link, or a clear explanation
     *         when the meeting was not created
     */
    String schedule(String startDateTime, String title, String attendeeEmails, String notes);
}
