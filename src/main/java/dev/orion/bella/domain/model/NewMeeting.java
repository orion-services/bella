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
package dev.orion.bella.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * Data required to create an online meeting. The provider assigns the id and the Google Meet link.
 *
 * @author Rodrigo Prestes Machado
 */
public final class NewMeeting {

    private final String title;
    private final Instant start;
    private final Instant end;
    private final List<String> attendeeEmails;
    private final String notes;
    private final String clientPhone;

    /**
     * Creates an online meeting request.
     *
     * @param title          meeting title
     * @param start          inclusive UTC start
     * @param end            exclusive UTC end
     * @param attendeeEmails attendee e-mail addresses; may be empty when the conversation has a phone
     * @param notes          optional subject the student chose to share; blank becomes {@code null}
     * @param clientPhone    WhatsApp number, or {@code null}
     */
    public NewMeeting(String title, Instant start, Instant end, List<String> attendeeEmails, String notes,
            String clientPhone) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("A reunião precisa de um título.");
        }
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("A reunião precisa ter início antes do fim.");
        }
        List<String> emails = List.copyOf(attendeeEmails == null ? List.of() : attendeeEmails);
        String phone = clientPhone == null || clientPhone.isBlank() ? null : clientPhone.trim();
        if (emails.isEmpty() && phone == null) {
            throw new IllegalArgumentException(
                    "A reunião precisa do e-mail do estudante ou do telefone da conversa.");
        }
        this.title = title.trim();
        this.start = start;
        this.end = end;
        this.attendeeEmails = emails;
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
        this.clientPhone = phone;
    }

    public String getTitle() {
        return title;
    }

    public Instant getStart() {
        return start;
    }

    public Instant getEnd() {
        return end;
    }

    public List<String> getAttendeeEmails() {
        return attendeeEmails;
    }

    /**
     * Returns the subject the student chose to share ahead of the meeting.
     *
     * @return the notes, or {@code null} when the student did not want to advance the subject
     */
    public String getNotes() {
        return notes;
    }

    /**
     * Returns the WhatsApp number bound to this booking.
     *
     * @return the student phone, or {@code null} when the conversation had none
     */
    public String getClientPhone() {
        return clientPhone;
    }
}
