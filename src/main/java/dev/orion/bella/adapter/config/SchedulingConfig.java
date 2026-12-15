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

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * Typed {@code scheduling.*} configuration. Defaults match the professor's online office hours.
 * Secrets never belong in this mapping.
 *
 * @author Rodrigo Prestes Machado
 */
@ConfigMapping(prefix = "scheduling")
public interface SchedulingConfig {

    /**
     * Active calendar provider. {@code google} uses the MCP adapter; {@code fake} is the test double.
     *
     * @return provider key
     */
    @WithDefault("google")
    String calendarProvider();

    /**
     * Google Calendar id that receives the meetings. An e-mail selects that calendar.
     *
     * @return calendar id, for example the professor's institutional address
     */
    @WithDefault("rodrigo.prestes@poa.ifrs.edu.br")
    String calendarId();

    /**
     * Default meeting length.
     *
     * @return meeting length in minutes
     */
    @WithDefault("60")
    int meetingDurationMinutes();

    /**
     * Days of the week on which meetings may be booked.
     *
     * @return weekdays on which a meeting may be booked
     */
    @WithDefault("FRIDAY")
    List<DayOfWeek> availableWeekdays();

    /**
     * Comma-separated local windows, each {@code HH:mm-HH:mm}.
     *
     * @return the raw window list
     */
    @WithDefault("15:00-17:00")
    String availableHours();

    /**
     * Time zone used to interpret and display scheduling data.
     *
     * @return IANA time zone
     */
    @WithDefault("America/Sao_Paulo")
    String timezone();

    /**
     * How far ahead free slots may be searched.
     *
     * @return how many local days ahead, counting today, may be searched
     */
    @WithDefault("30")
    int searchWindowDays();

    /**
     * Controls whether Bella offers options or books the earliest slot directly.
     *
     * @return {@code true} when Bella must offer options and wait
     */
    @WithDefault("true")
    boolean presentOptionsToUser();

    /**
     * Maximum number of options shown to the student at once.
     *
     * @return how many options to offer when the student chooses
     */
    @WithDefault("5")
    int maxOptionsToPresent();

    /**
     * Minimum lead time required to create a new meeting.
     *
     * @return minimum hours between now and a new meeting
     */
    @WithDefault("24")
    int minNoticeHours();

    /**
     * Minimum hours before the current start to move or cancel a meeting.
     * Absent means there is no extra restriction.
     *
     * @return the notice, or empty
     */
    Optional<Integer> minChangeNoticeHours();

    /**
     * Controls attendee notifications sent by the calendar provider.
     *
     * @return whether the provider should notify attendees on create, move and cancel
     */
    @WithDefault("true")
    boolean notifyAttendees();
}
