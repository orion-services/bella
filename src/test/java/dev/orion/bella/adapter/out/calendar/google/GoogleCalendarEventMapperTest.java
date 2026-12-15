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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.NewMeeting;

/**
 * Parser and request tests for the Google Calendar MCP adapter. No network.
 *
 * @author Rodrigo Prestes Machado
 */
class GoogleCalendarEventMapperTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String CALENDAR = "rodrigo.prestes@poa.ifrs.edu.br";

    private final ObjectMapper objectMapper = new ObjectMapper();

    {
        objectMapper.setDefaultPropertyInclusion(JsonInclude.Include.NON_NULL);
    }
    private final GoogleCalendarEventMapper mapper = new GoogleCalendarEventMapper(objectMapper);
    private final GoogleCalendarPayloads payloads = new GoogleCalendarPayloads(objectMapper, CALENDAR);

    @Test
    void readsAnOnlineEventCreatedByBella() {
        String json = """
                {
                  "events": [
                    {
                      "id": "evt1",
                      "summary": "Atendimento CPW2",
                      "start": {"dateTime": "2026-12-18T15:00:00-03:00", "timeZone": "America/Sao_Paulo"},
                      "end": {"dateTime": "2026-12-18T16:00:00-03:00", "timeZone": "America/Sao_Paulo"},
                      "status": "confirmed",
                      "attendees": [{"email": "ana@aluno.edu"}],
                      "hangoutLink": "https://meet.google.com/abc-defg-hij",
                      "extendedProperties": {"private": {"bellaCreated": "true", "bellaClientPhone": "5553999999999",
                        "bellaStudentEmail": "Ana@Aluno.edu"}}
                    }
                  ]
                }
                """;

        CalendarEvent event = mapper.parseEvents(json, ZONE).get(0);

        assertEquals("evt1", event.getId());
        assertTrue(event.isCreatedByBella());
        assertEquals("https://meet.google.com/abc-defg-hij", event.getConferenceLink());
        assertEquals("5553999999999", event.getClientPhone());
        assertEquals("ana@aluno.edu", event.getStudentEmail());
        assertEquals(List.of("ana@aluno.edu"), event.getAttendeeEmails());
    }

    @Test
    void createPayloadRequestsMeetOnTheProfessorCalendar() {
        NewMeeting meeting = new NewMeeting("Atendimento CPW2",
                Instant.parse("2026-12-18T18:00:00Z"), Instant.parse("2026-12-18T19:00:00Z"),
                List.of("ana@aluno.edu"), "Vue", "5553999999999");

        var node = payloads.createEvent(meeting, ZONE, true);

        assertEquals(CALENDAR, node.get("calendarId").asText());
        assertEquals("hangoutsMeet", node.path("conferenceData").path("createRequest")
                .path("conferenceSolutionKey").path("type").asText());
        assertEquals("true", node.path("extendedProperties").path("private").path("bellaCreated").asText());
        assertEquals("ana@aluno.edu",
                node.path("extendedProperties").path("private").path("bellaStudentEmail").asText());
        assertEquals("all", node.get("sendUpdates").asText());
        assertTrue(node.path("location").isMissingNode());
    }
}
