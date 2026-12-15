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
package dev.orion.bella.domain.port.in;

/**
 * Chooses which free online slots Bella should show before booking or moving a meeting.
 *
 * <p>Never throws. The result tells the assistant to present the options and wait.
 *
 * @author Rodrigo Prestes Machado
 */
public interface SuggestMeetingSlotsUseCase {

    /**
     * Suggests slots inside the optional local-date range.
     *
     * @param fromDate       inclusive start date ({@code yyyy-MM-dd}), or blank for today
     * @param toDate         inclusive end date ({@code yyyy-MM-dd}), or blank for the configured horizon
     * @param excludeEventId event to ignore as a conflict, used when moving that event; blank for a new meeting
     * @return the options the assistant should present, or a clear explanation when there are none
     */
    String suggest(String fromDate, String toDate, String excludeEventId);
}
