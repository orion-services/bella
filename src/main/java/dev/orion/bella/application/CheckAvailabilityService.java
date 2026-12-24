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
import java.util.List;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.model.TimeSlot;
import dev.orion.bella.domain.port.in.CheckAvailabilityUseCase;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.scheduling.SearchWindow;
import dev.orion.bella.domain.scheduling.SlotPlanner;

/**
 * Lists free slots by crossing the calendar with the scheduling rules.
 *
 * <p>Plain Java: wiring lives in {@code dev.orion.bella.adapter.config.ApplicationBeans}.
 *
 * @author Rodrigo Prestes Machado
 */
public class CheckAvailabilityService implements CheckAvailabilityUseCase {

    private static final Logger LOG = Logger.getLogger(CheckAvailabilityService.class.getName());

    private final CalendarPort calendarPort;
    private final SchedulingRules rules;
    private final Clock clock;
    private final SlotPlanner planner = new SlotPlanner();

    /**
     * Creates the use case.
     *
     * @param calendarPort calendar provider
     * @param rules        scheduling rules
     * @param clock        source of the current instant
     */
    public CheckAvailabilityService(CalendarPort calendarPort, SchedulingRules rules, Clock clock) {
        this.calendarPort = calendarPort;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    public String check(String fromDate, String toDate) {
        try {
            Instant from = SchedulingTexts.parseOptionalDate(fromDate, rules.getTimezone(), true);
            Instant to = SchedulingTexts.parseOptionalDate(toDate, rules.getTimezone(), false);
            if (from != null && to != null && !from.isBefore(to)) {
                return "A data final precisa ser igual ou posterior à data inicial.";
            }
            SearchWindow window = planner.searchWindow(rules, clock, from, to);
            if (window.isEmpty()) {
                return SchedulingTexts.outsideWindow(rules, clock, fromDate, toDate);
            }
            List<CalendarEvent> events = calendarPort.listEvents(window.getFrom().minus(Duration.ofDays(1)),
                    window.getTo());
            List<TimeSlot> slots = planner.availableSlots(rules, clock, events, from, to, null);
            if (slots.isEmpty()) {
                return SchedulingTexts.NO_SLOTS;
            }
            return SchedulingTexts.availability(slots, rules);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        } catch (CalendarAccessException exception) {
            return SchedulingTexts.unavailable(LOG, exception);
        } catch (RuntimeException exception) {
            return SchedulingTexts.unexpected(LOG, exception);
        }
    }
}
