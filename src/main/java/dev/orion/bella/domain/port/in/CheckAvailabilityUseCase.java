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
 * Lists free meeting times inside the configured rules. Not offered to the model:
 * {@link SuggestMeetingSlotsUseCase} is what the student sees.
 *
 * @author Rodrigo Prestes Machado
 */
public interface CheckAvailabilityUseCase {

    /**
     * Lists free slots between the given local dates, clamped to the configured search window.
     *
     * @param fromDate inclusive start date ({@code yyyy-MM-dd}), or blank for today
     * @param toDate   inclusive end date ({@code yyyy-MM-dd}), or blank for the configured horizon
     * @return the free slots, or a clear explanation when there are none or the request is invalid
     */
    String check(String fromDate, String toDate);
}
