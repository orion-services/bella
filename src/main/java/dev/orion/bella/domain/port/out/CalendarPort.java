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

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.NewMeeting;

/**
 * Driven port for one calendar provider (Google Calendar, and later others).
 *
 * <p>Every meeting Bella creates is online and includes a video-conference link. Updating the
 * time keeps the same event id and the same conference link.
 *
 * @author Rodrigo Prestes Machado
 */
public interface CalendarPort {

    /**
     * Lists events that overlap {@code [from, to)}.
     *
     * @param from inclusive range start, UTC
     * @param to   exclusive range end, UTC
     * @return the events in that range, including all-day, provisional and free events
     * @throws CalendarAccessException if the provider could not be reached
     */
    List<CalendarEvent> listEvents(Instant from, Instant to);

    /**
     * Loads one event by id.
     *
     * @param eventId provider event id
     * @return the event, or empty when it does not exist or was already removed
     * @throws CalendarAccessException if the provider could not be reached
     */
    Optional<CalendarEvent> findEvent(String eventId);

    /**
     * Creates an online event, requests a video-conference link and marks it as created by Bella.
     *
     * @param meeting         title, interval, attendees and optional notes
     * @param notifyAttendees whether the provider should e-mail the attendees
     * @return the created event, including its id and conference link
     * @throws CalendarConflictException if the provider rejects the time as taken
     * @throws CalendarAccessException   if the provider could not be reached
     */
    CalendarEvent createEvent(NewMeeting meeting, boolean notifyAttendees);

    /**
     * Moves an existing event. Does not create a second event and does not replace the conference link.
     *
     * @param eventId         id of the event to move
     * @param start           new inclusive UTC start
     * @param end             new exclusive UTC end
     * @param notifyAttendees whether the provider should e-mail the attendees
     * @return the updated event, with the same id
     * @throws CalendarEventNotFoundException if the event is already gone
     * @throws CalendarConflictException      if the provider rejects the new time
     * @throws CalendarAccessException        if the provider could not be reached
     */
    CalendarEvent updateEventTime(String eventId, Instant start, Instant end, boolean notifyAttendees);

    /**
     * Cancels an existing event.
     *
     * @param eventId         id of the event to cancel
     * @param notifyAttendees whether the provider should e-mail the attendees
     * @throws CalendarEventNotFoundException if the event is already gone
     * @throws CalendarAccessException        if the provider could not be reached
     */
    void cancelEvent(String eventId, boolean notifyAttendees);
}
