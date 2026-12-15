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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A calendar event as the scheduling rules see it, independent of the provider.
 *
 * <p>Instants are UTC. {@code createdByBella} is a provider-neutral flag: each adapter decides
 * how that mark is stored.
 *
 * @author Rodrigo Prestes Machado
 */
public final class CalendarEvent {

    private final String id;
    private final String title;
    private final Instant start;
    private final Instant end;
    private final boolean allDay;
    private final List<String> attendeeEmails;
    private final String conferenceLink;
    private final boolean createdByBella;
    private final boolean cancelled;
    private final boolean tentative;
    private final boolean showAsFree;
    private final String clientPhone;
    private final String studentEmail;

    /**
     * Creates a calendar event that may carry the student's WhatsApp number.
     *
     * @param id              provider event id
     * @param title           event title, possibly empty
     * @param start           inclusive UTC start
     * @param end             exclusive UTC end
     * @param allDay          whether the event blocks whole local days
     * @param attendeeEmails  attendee e-mail addresses
     * @param conferenceLink  video-conference link, or {@code null} when there is none
     * @param createdByBella  whether this agent created the event
     * @param cancelled       whether the provider already cancelled it
     * @param tentative       whether the event is provisional and still blocks time
     * @param showAsFree      whether the event is marked free and does not block time
     * @param clientPhone     WhatsApp number, or {@code null}
     */
    public CalendarEvent(String id, String title, Instant start, Instant end, boolean allDay,
            List<String> attendeeEmails, String conferenceLink, boolean createdByBella, boolean cancelled,
            boolean tentative, boolean showAsFree, String clientPhone) {
        this(id, title, start, end, allDay, attendeeEmails, conferenceLink, createdByBella, cancelled, tentative,
                showAsFree, clientPhone, null);
    }

    /**
     * Creates a calendar event that may carry the student's phone and account e-mail.
     *
     * @param id              provider event id
     * @param title           event title, possibly empty
     * @param start           inclusive UTC start
     * @param end             exclusive UTC end
     * @param allDay          whether the event blocks whole local days
     * @param attendeeEmails  attendee e-mail addresses
     * @param conferenceLink  video-conference link, or {@code null} when there is none
     * @param createdByBella  whether this agent created the event
     * @param cancelled       whether the provider already cancelled it
     * @param tentative       whether the event is provisional and still blocks time
     * @param showAsFree      whether the event is marked free and does not block time
     * @param clientPhone     WhatsApp number, or {@code null}
     * @param studentEmail    account e-mail stored with the event, or {@code null} on older events
     */
    public CalendarEvent(String id, String title, Instant start, Instant end, boolean allDay,
            List<String> attendeeEmails, String conferenceLink, boolean createdByBella, boolean cancelled,
            boolean tentative, boolean showAsFree, String clientPhone, String studentEmail) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("O evento precisa de um id.");
        }
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("O evento " + id + " precisa ter início antes do fim.");
        }
        this.id = id;
        this.title = title == null ? "" : title;
        this.start = start;
        this.end = end;
        this.allDay = allDay;
        this.attendeeEmails = List.copyOf(attendeeEmails == null ? List.of() : attendeeEmails);
        this.conferenceLink = conferenceLink == null || conferenceLink.isBlank() ? null : conferenceLink;
        this.createdByBella = createdByBella;
        this.cancelled = cancelled;
        this.tentative = tentative;
        this.showAsFree = showAsFree;
        this.clientPhone = clientPhone == null || clientPhone.isBlank() ? null : clientPhone.trim();
        this.studentEmail = blankToNull(studentEmail);
    }

    private static String blankToNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public String getId() {
        return id;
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

    public boolean isAllDay() {
        return allDay;
    }

    public List<String> getAttendeeEmails() {
        return attendeeEmails;
    }

    public String getConferenceLink() {
        return conferenceLink;
    }

    public boolean isCreatedByBella() {
        return createdByBella;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public boolean isTentative() {
        return tentative;
    }

    public boolean isShowAsFree() {
        return showAsFree;
    }

    /**
     * Returns the WhatsApp number stored with this event.
     *
     * @return the student phone, or {@code null} when none was stored
     */
    public String getClientPhone() {
        return clientPhone;
    }

    /**
     * Returns the account e-mail stored with this event.
     *
     * @return the student e-mail, or {@code null} when the event was created before that mark
     */
    public String getStudentEmail() {
        return studentEmail;
    }

    /**
     * Returns a copy with a new interval, keeping the id, the link and the Bella mark.
     *
     * @param newStart new inclusive UTC start
     * @param newEnd   new exclusive UTC end
     * @return the moved event
     */
    public CalendarEvent withInterval(Instant newStart, Instant newEnd) {
        return new CalendarEvent(id, title, newStart, newEnd, allDay, new ArrayList<>(attendeeEmails),
                conferenceLink, createdByBella, cancelled, tentative, showAsFree, clientPhone, studentEmail);
    }
}
