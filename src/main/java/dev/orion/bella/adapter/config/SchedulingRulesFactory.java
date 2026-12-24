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
package dev.orion.bella.adapter.config;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.model.TimeWindow;

/**
 * Maps {@link SchedulingConfig} into {@link SchedulingRules}. Invalid values throw
 * {@link IllegalArgumentException} with the property name, which aborts application startup.
 *
 * @author Rodrigo Prestes Machado
 */
public final class SchedulingRulesFactory {

    private SchedulingRulesFactory() {
    }

    /**
     * Converts and validates the configuration.
     *
     * @param config typed scheduling configuration
     * @return rules the application layer can use without Quarkus types
     */
    public static SchedulingRules create(SchedulingConfig config) {
        if (config.calendarProvider() == null || config.calendarProvider().isBlank()) {
            throw new IllegalArgumentException(
                    "Configuração inválida: scheduling.calendar-provider não pode ficar vazio.");
        }
        if (config.calendarId() == null || config.calendarId().isBlank()) {
            throw new IllegalArgumentException(
                    "Configuração inválida: scheduling.calendar-id não pode ficar vazio.");
        }
        ZoneId zone;
        try {
            zone = ZoneId.of(config.timezone());
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException(
                    "Configuração inválida: scheduling.timezone deve ser um fuso IANA, por exemplo America/Sao_Paulo.");
        }
        return SchedulingRules.of(config.meetingDurationMinutes(), config.availableWeekdays(),
                parseHours(config.availableHours()), zone, config.searchWindowDays(), config.presentOptionsToUser(),
                config.maxOptionsToPresent(), config.minNoticeHours(), config.minChangeNoticeHours(),
                config.notifyAttendees());
    }

    /**
     * Parses {@code HH:mm-HH:mm} windows separated by commas.
     *
     * @param raw the {@code scheduling.available-hours} value
     * @return the windows, in the order they were written
     */
    static List<TimeWindow> parseHours(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(
                    "Configuração inválida: scheduling.available-hours deve ter ao menos uma janela HH:mm-HH:mm.");
        }
        List<TimeWindow> windows = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] bounds = trimmed.split("-");
            if (bounds.length != 2) {
                throw invalidWindow(trimmed);
            }
            try {
                windows.add(new TimeWindow(LocalTime.parse(bounds[0].trim()), LocalTime.parse(bounds[1].trim())));
            } catch (DateTimeParseException | IllegalArgumentException exception) {
                throw invalidWindow(trimmed);
            }
        }
        if (windows.isEmpty()) {
            throw new IllegalArgumentException(
                    "Configuração inválida: scheduling.available-hours deve ter ao menos uma janela HH:mm-HH:mm.");
        }
        return List.copyOf(windows);
    }

    private static IllegalArgumentException invalidWindow(String window) {
        return new IllegalArgumentException(
                "Configuração inválida: scheduling.available-hours tem a janela \"" + window
                        + "\". Use HH:mm-HH:mm com início antes do fim.");
    }
}
