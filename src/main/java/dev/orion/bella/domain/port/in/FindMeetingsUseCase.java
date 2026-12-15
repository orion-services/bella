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
 * Finds future online meetings created by Bella so the student can move or cancel one.
 *
 * @author Rodrigo Prestes Machado
 */
public interface FindMeetingsUseCase {

    /**
     * Lists future meetings created by Bella for this student, from any conversation.
     *
     * @param attendeeEmail ignored. The account e-mail or the phone identifies the student
     * @param fromDate      optional inclusive start date ({@code yyyy-MM-dd})
     * @param toDate        optional inclusive end date ({@code yyyy-MM-dd})
     * @param titleQuery    optional case-insensitive fragment of the title
     * @return the matching meetings, or a clear explanation when there are none
     */
    String find(String attendeeEmail, String fromDate, String toDate, String titleQuery);
}
