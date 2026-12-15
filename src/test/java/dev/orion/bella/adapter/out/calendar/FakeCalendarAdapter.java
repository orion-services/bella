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
package dev.orion.bella.adapter.out.calendar;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.NewMeeting;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarPort;
import io.quarkus.arc.properties.IfBuildProperty;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Calendar used by {@code @QuarkusTest} so the application can boot without the Google MCP server.
 *
 * @author Rodrigo Prestes Machado
 */
@IfBuildProperty(name = "scheduling.calendar-provider", stringValue = "fake")
@ApplicationScoped
public class FakeCalendarAdapter implements CalendarPort {

    @Override
    public List<CalendarEvent> listEvents(Instant from, Instant to) {
        return List.of();
    }

    @Override
    public Optional<CalendarEvent> findEvent(String eventId) {
        return Optional.empty();
    }

    @Override
    public CalendarEvent createEvent(NewMeeting meeting, boolean notifyAttendees) {
        throw new CalendarAccessException("A agenda de teste não grava eventos.");
    }

    @Override
    public CalendarEvent updateEventTime(String eventId, Instant start, Instant end, boolean notifyAttendees) {
        throw new CalendarAccessException("A agenda de teste não grava eventos.");
    }

    @Override
    public void cancelEvent(String eventId, boolean notifyAttendees) {
        throw new CalendarAccessException("A agenda de teste não grava eventos.");
    }
}
