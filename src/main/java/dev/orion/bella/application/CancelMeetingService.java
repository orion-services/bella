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
import java.util.logging.Logger;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.port.in.CancelMeetingUseCase;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarEventNotFoundException;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.port.out.CurrentStudent;

/**
 * Cancels a Bella meeting after the student confirms, or explains why it cannot be cancelled.
 *
 * @author Rodrigo Prestes Machado
 */
public class CancelMeetingService implements CancelMeetingUseCase {

    private static final Logger LOG = Logger.getLogger(CancelMeetingService.class.getName());

    private final CalendarPort calendarPort;
    private final SchedulingRules rules;
    private final Clock clock;
    private final CurrentStudent currentStudent;

    /**
     * Creates the use case for one conversation.
     *
     * @param calendarPort   calendar provider
     * @param rules          scheduling rules
     * @param clock          source of the current instant
     * @param currentStudent identity of the open conversation, or {@link CurrentStudent#none()}
     */
    public CancelMeetingService(CalendarPort calendarPort, SchedulingRules rules, Clock clock,
            CurrentStudent currentStudent) {
        this.calendarPort = calendarPort;
        this.rules = rules;
        this.clock = clock;
        this.currentStudent = currentStudent == null ? CurrentStudent.none() : currentStudent;
    }

    @Override
    public String cancel(String eventId, String reason, boolean confirmedByUser) {
        try {
            String id = SchedulingTexts.requireEventId(eventId);
            CalendarEvent current = calendarPort.findEvent(id).orElse(null);
            if (current == null) {
                return "Não encontrei essa reunião. Ela pode já ter sido cancelada.";
            }
            String notMine = SchedulingTexts.notThisConversation(current, currentStudent.phone(),
                    currentStudent.email());
            if (notMine != null) {
                return notMine;
            }
            String refusal = SchedulingTexts.refusalToChange(current, rules, clock, "cancelar");
            if (refusal != null) {
                return refusal;
            }
            if (!confirmedByUser) {
                return "Antes de cancelar, confirme com o estudante, citando o título e o horário.\nTítulo: "
                        + current.getTitle() + "\nData e hora: "
                        + SchedulingTexts.formatInterval(current.getStart(), current.getEnd(), rules.getTimezone())
                        + "\nID: " + current.getId()
                        + "\nSó chame o cancelamento de novo depois que o estudante confirmar.";
            }
            calendarPort.cancelEvent(id, rules.isNotifyAttendees() && !current.getAttendeeEmails().isEmpty());
            String confirmation = "Reunião cancelada.\nTítulo: " + current.getTitle() + "\nData e hora: "
                    + SchedulingTexts.formatInterval(current.getStart(), current.getEnd(), rules.getTimezone())
                    + "\nID: " + current.getId()
                    + (current.getAttendeeEmails().isEmpty()
                            ? "\nInforme ao estudante qual reunião foi cancelada. Não há aviso por e-mail."
                            : "\nInforme ao estudante qual reunião foi cancelada. O cancelamento também é avisado no e-mail.");
            if (reason != null && !reason.isBlank()) {
                confirmation += "\nMotivo: " + reason.trim();
            }
            return confirmation;
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (CalendarEventNotFoundException exception) {
            return "Não encontrei essa reunião. Ela pode já ter sido cancelada.";
        } catch (CalendarAccessException exception) {
            return SchedulingTexts.unavailable(LOG, exception);
        } catch (RuntimeException exception) {
            return SchedulingTexts.unexpected(LOG, exception);
        }
    }
}
