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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.port.in.FindMeetingsUseCase;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.port.out.CurrentStudent;

/**
 * Lists future meetings created by Bella so one of them can be moved or cancelled.
 *
 * @author Rodrigo Prestes Machado
 */
public class FindMeetingsService implements FindMeetingsUseCase {

    private static final Logger LOG = Logger.getLogger(FindMeetingsService.class.getName());

    /** How far ahead an existing meeting is still looked up. */
    private static final int LOOKAHEAD_DAYS = 365;

    private final CalendarPort calendarPort;
    private final SchedulingRules rules;
    private final Clock clock;
    private final CurrentStudent currentStudent;

    /**
     * Creates the use case for one conversation.
     *
     * @param calendarPort   calendar provider
     * @param rules          scheduling rules, used for the time zone and the displayed times
     * @param clock          source of the current instant
     * @param currentStudent identity of the open conversation, or {@link CurrentStudent#none()}
     */
    public FindMeetingsService(CalendarPort calendarPort, SchedulingRules rules, Clock clock,
            CurrentStudent currentStudent) {
        this.calendarPort = calendarPort;
        this.rules = rules;
        this.clock = clock;
        this.currentStudent = currentStudent == null ? CurrentStudent.none() : currentStudent;
    }

    @Override
    public String find(String attendeeEmail, String fromDate, String toDate, String titleQuery) {
        // A typed address must not hide meetings that already belong to this student.
        try {
            Instant now = clock.instant();
            Instant requestedFrom = SchedulingTexts.parseOptionalDate(fromDate, rules.getTimezone(), true);
            Instant requestedTo = SchedulingTexts.parseOptionalDate(toDate, rules.getTimezone(), false);
            Instant from = requestedFrom == null || requestedFrom.isBefore(now) ? now : requestedFrom;
            Instant to = requestedTo == null ? now.plus(Duration.ofDays(LOOKAHEAD_DAYS)) : requestedTo;
            if (!from.isBefore(to)) {
                return "Não encontrei atendimentos futuros marcados por mim com esses filtros.";
            }
            String title = blankToNull(titleQuery);
            String phone = SchedulingTexts.normalizeClientPhone(currentStudent.phone());
            String ownerEmail = SchedulingTexts.normalizeEmail(currentStudent.email());
            if (phone == null && ownerEmail == null) {
                return "Para localizar o atendimento preciso do e-mail do estudante ou do telefone da conversa.";
            }
            List<CalendarEvent> matches = new ArrayList<>();
            for (CalendarEvent event : calendarPort.listEvents(from, to)) {
                if (matches(event, now, from, to, title, phone, ownerEmail)) {
                    matches.add(event);
                }
            }
            matches.sort(Comparator.comparing(CalendarEvent::getStart));
            if (matches.isEmpty()) {
                return "Não encontrei atendimentos futuros marcados por mim com esses filtros.";
            }
            return format(matches);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (CalendarAccessException exception) {
            return SchedulingTexts.unavailable(LOG, exception);
        } catch (RuntimeException exception) {
            return SchedulingTexts.unexpected(LOG, exception);
        }
    }

    private boolean matches(CalendarEvent event, Instant now, Instant from, Instant to, String title, String phone,
            String ownerEmail) {
        if (!event.isCreatedByBella() || event.isCancelled() || event.getStart().isBefore(now)) {
            return false;
        }
        if (event.getStart().isBefore(from) || !event.getStart().isBefore(to)) {
            return false;
        }
        if (!SchedulingTexts.sameStudent(event, phone, ownerEmail)) {
            return false;
        }
        return title == null
                || event.getTitle().toLowerCase(Locale.ROOT).contains(title.toLowerCase(Locale.ROOT));
    }

    private String format(List<CalendarEvent> matches) {
        String intro = matches.size() == 1
                ? "Encontrei um atendimento futuro marcado por mim:"
                : "Encontrei mais de um atendimento futuro marcado por mim. Peça ao estudante para indicar qual deseja alterar:";
        StringBuilder text = new StringBuilder(intro);
        int index = 1;
        for (CalendarEvent event : matches) {
            text.append("\n").append(index++).append(". ").append(event.getTitle()).append(" — ")
                    .append(SchedulingTexts.formatInterval(event.getStart(), event.getEnd(), rules.getTimezone()))
                    .append(" — ID: ").append(event.getId()).append(" — participantes: ")
                    .append(event.getAttendeeEmails().isEmpty()
                            ? "sem e-mail" : String.join(", ", event.getAttendeeEmails()))
                    .append(" — link: ").append(SchedulingTexts.linkOf(event));
        }
        return text.toString();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
