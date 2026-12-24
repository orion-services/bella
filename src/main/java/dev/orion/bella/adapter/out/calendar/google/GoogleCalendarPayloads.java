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
package dev.orion.bella.adapter.out.calendar.google;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import dev.orion.bella.domain.model.NewMeeting;

/**
 * JSON arguments for the Google Calendar MCP tools. Only this provider knows those tool names.
 * Every event is an online meeting and requests a Google Meet link.
 *
 * @author Rodrigo Prestes Machado
 */
final class GoogleCalendarPayloads {

    /** Private extended property that marks an event as created by Bella. */
    static final String BELLA_CREATED_KEY = "bellaCreated";

    /** Private extended property with the student's WhatsApp number. */
    static final String BELLA_CLIENT_PHONE_KEY = "bellaClientPhone";

    /** Private extended property with the student's account e-mail. */
    static final String BELLA_STUDENT_EMAIL_KEY = "bellaStudentEmail";

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private final ObjectMapper objectMapper;
    private final String calendarId;

    GoogleCalendarPayloads(ObjectMapper objectMapper, String calendarId) {
        this.objectMapper = objectMapper;
        this.calendarId = calendarId;
    }

    ObjectNode listEvents(Instant from, Instant to, ZoneId zone) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("calendarId", calendarId);
        node.put("timeMin", format(from, zone));
        node.put("timeMax", format(to, zone));
        node.put("timeZone", zone.getId());
        return node;
    }

    ObjectNode getEvent(String eventId) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("calendarId", calendarId);
        node.put("eventId", eventId);
        return node;
    }

    /**
     * Creates an online event marked as Bella's and requests a Google Meet link.
     * {@code notify} becomes {@code sendUpdates=all} or {@code none}.
     */
    ObjectNode createEvent(NewMeeting meeting, ZoneId zone, boolean notify) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("calendarId", calendarId);
        node.put("summary", meeting.getTitle());
        node.put("start", format(meeting.getStart(), zone));
        node.put("end", format(meeting.getEnd(), zone));
        node.put("timeZone", zone.getId());
        node.put("sendUpdates", notify ? "all" : "none");
        node.put("allowDuplicates", false);
        if (!meeting.getAttendeeEmails().isEmpty()) {
            ArrayNode attendees = node.putArray("attendees");
            for (String email : meeting.getAttendeeEmails()) {
                attendees.addObject().put("email", email);
            }
        }
        ObjectNode conference = node.putObject("conferenceData").putObject("createRequest");
        conference.put("requestId", UUID.randomUUID().toString());
        conference.putObject("conferenceSolutionKey").put("type", "hangoutsMeet");
        String description = descriptionOf(meeting);
        if (description != null) {
            node.put("description", description);
        }
        ObjectNode properties = node.putObject("extendedProperties").putObject("private");
        properties.put(BELLA_CREATED_KEY, "true");
        if (meeting.getClientPhone() != null) {
            properties.put(BELLA_CLIENT_PHONE_KEY, meeting.getClientPhone());
        }
        if (!meeting.getAttendeeEmails().isEmpty()) {
            properties.put(BELLA_STUDENT_EMAIL_KEY, meeting.getAttendeeEmails().get(0));
        }
        return node;
    }

    /**
     * Description stored on the event. The WhatsApp number comes first so the professor can
     * reach the student; notes the student chose to share follow it.
     *
     * @param meeting meeting being created
     * @return the description, or {@code null} when there is nothing to store
     */
    static String descriptionOf(NewMeeting meeting) {
        String phone = meeting.getClientPhone();
        String notes = meeting.getNotes();
        if (phone == null && notes == null) {
            return null;
        }
        if (phone == null) {
            return notes;
        }
        String line = "WhatsApp: +" + phone;
        if (notes == null) {
            return line;
        }
        return line + "\n\n" + notes;
    }

    /**
     * Moves an event by patching only the interval. Conference data is omitted so the Meet link stays.
     */
    ObjectNode updateTime(String eventId, Instant start, Instant end, ZoneId zone, boolean notify) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("calendarId", calendarId);
        node.put("eventId", eventId);
        node.put("start", format(start, zone));
        node.put("end", format(end, zone));
        node.put("timeZone", zone.getId());
        node.put("sendUpdates", notify ? "all" : "none");
        node.put("checkConflicts", false);
        return node;
    }

    ObjectNode deleteEvent(String eventId, boolean notify) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("calendarId", calendarId);
        node.put("eventId", eventId);
        node.put("sendUpdates", notify ? "all" : "none");
        return node;
    }

    private static String format(Instant instant, ZoneId zone) {
        return ISO_OFFSET.format(instant.atZone(zone));
    }
}
