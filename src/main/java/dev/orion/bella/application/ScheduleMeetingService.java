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
package dev.orion.bella.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.NewMeeting;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.model.TimeSlot;
import dev.orion.bella.domain.port.in.ScheduleMeetingUseCase;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarConflictException;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.port.out.CurrentStudent;
import dev.orion.bella.domain.scheduling.SearchWindow;
import dev.orion.bella.domain.scheduling.SlotPlanner;

/**
 * Books an online meeting after rechecking that the chosen slot is still free and allowed.
 *
 * <p>Plain Java: wiring lives in {@code dev.orion.bella.adapter.config.ApplicationBeans}.
 *
 * @author Rodrigo Prestes Machado
 */
public class ScheduleMeetingService implements ScheduleMeetingUseCase {

    private static final Logger LOG = Logger.getLogger(ScheduleMeetingService.class.getName());

    private final CalendarPort calendarPort;
    private final SchedulingRules rules;
    private final Clock clock;
    private final CurrentStudent currentStudent;
    private final SlotPlanner planner = new SlotPlanner();

    /**
     * Creates the use case for one conversation.
     *
     * @param calendarPort   calendar provider
     * @param rules          scheduling rules
     * @param clock          source of the current instant
     * @param currentStudent identity of the open conversation, or {@link CurrentStudent#none()}
     */
    public ScheduleMeetingService(CalendarPort calendarPort, SchedulingRules rules, Clock clock,
            CurrentStudent currentStudent) {
        this.calendarPort = calendarPort;
        this.rules = rules;
        this.clock = clock;
        this.currentStudent = currentStudent == null ? CurrentStudent.none() : currentStudent;
    }

    @Override
    public String schedule(String startDateTime, String title, String attendeeEmails, String notes) {
        try {
            // The tool may send a title. The calendar event stays generic.
            String meetingTitle = SchedulingTexts.DEFAULT_TITLE;
            List<String> emails = accountEmail();
            String clientPhone = SchedulingTexts.normalizeClientPhone(currentStudent.phone());
            if (emails.isEmpty() && clientPhone == null) {
                return "A reunião precisa do e-mail do estudante ou do telefone da conversa.";
            }
            Instant start = SchedulingTexts.parseStart(startDateTime, rules.getTimezone());
            Instant end = start.plus(Duration.ofMinutes(rules.getMeetingDurationMinutes()));
            List<CalendarEvent> events = loadEvents();
            Optional<CalendarEvent> existing = events.stream()
                    .filter(event -> SchedulingTexts.sameBooking(event, start, meetingTitle, emails, clientPhone))
                    .findFirst();
            if (existing.isPresent()) {
                return SchedulingTexts.booked(existing.get(), rules, true, null);
            }
            String rejection = rejection(start, events, null);
            if (rejection != null) {
                return rejection;
            }
            CalendarEvent created = calendarPort.createEvent(
                    new NewMeeting(meetingTitle, start, end, emails, notes, clientPhone),
                    rules.isNotifyAttendees() && !emails.isEmpty());
            return SchedulingTexts.booked(created, rules, false, notes);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (CalendarConflictException exception) {
            LOG.log(java.util.logging.Level.INFO, "O provedor recusou o horário escolhido", exception);
            return occupied();
        } catch (CalendarAccessException exception) {
            return SchedulingTexts.unavailable(LOG, exception);
        } catch (RuntimeException exception) {
            return SchedulingTexts.unexpected(LOG, exception);
        }
    }

    /**
     * The invitation always goes to the account e-mail. An address typed in the chat is ignored.
     * WhatsApp without an account e-mail keeps an empty list and is identified by the phone.
     *
     * @return the account e-mail, or an empty list when the student has none
     */
    private List<String> accountEmail() {
        String owner = SchedulingTexts.normalizeEmail(currentStudent.email());
        if (owner == null) {
            return List.of();
        }
        return List.of(owner);
    }

    private String rejection(Instant start, List<CalendarEvent> events, String excludeEventId) {
        ZoneId zone = rules.getTimezone();
        Instant dayFrom = start.atZone(zone).toLocalDate().atStartOfDay(zone).toInstant();
        Instant dayTo = start.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant();
        List<TimeSlot> allowed = planner.availableSlots(rules, clock, List.of(), dayFrom, dayTo, null);
        if (SchedulingTexts.matching(allowed, start).isEmpty()) {
            return "Esse horário está fora dos dias, das janelas ou da antecedência em que posso marcar.\n"
                    + SchedulingTexts.alternatives(offered(events, excludeEventId), rules);
        }
        List<TimeSlot> free = planner.availableSlots(rules, clock, events, dayFrom, dayTo, excludeEventId);
        if (SchedulingTexts.matching(free, start).isEmpty()) {
            return "Esse horário não está mais livre. Não marquei a reunião.\n"
                    + SchedulingTexts.alternatives(offered(events, excludeEventId), rules);
        }
        return null;
    }

    private String occupied() {
        try {
            return "Esse horário não está mais livre. Não marquei a reunião.\n"
                    + SchedulingTexts.alternatives(offered(loadEvents(), null), rules);
        } catch (CalendarAccessException exception) {
            return SchedulingTexts.unavailable(LOG, exception);
        } catch (RuntimeException exception) {
            return SchedulingTexts.unexpected(LOG, exception);
        }
    }

    private List<TimeSlot> offered(List<CalendarEvent> events, String excludeEventId) {
        return planner.present(planner.availableSlots(rules, clock, events, null, null, excludeEventId), rules);
    }

    private List<CalendarEvent> loadEvents() {
        SearchWindow window = planner.searchWindow(rules, clock, null, null);
        if (window.isEmpty()) {
            return List.of();
        }
        return calendarPort.listEvents(window.getFrom().minus(Duration.ofDays(1)),
                window.getTo().plus(Duration.ofDays(1)));
    }
}
