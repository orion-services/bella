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
package dev.orion.bella.domain.model;

/**
 * Result of routing one student message: which assistant answers, and the
 * standalone text used to retrieve context.
 *
 * <p>A blank search query means retrieval should use the student's message as written.</p>
 *
 * @author Rodrigo Prestes Machado
 */
public final class Classification {

    private final Intention intention;

    private final String searchQuery;

    /**
     * Creates a classification.
     *
     * @param intention   assistant that should answer; {@code null} stays with the teacher
     * @param searchQuery standalone retrieval text; blank when the student message is enough
     */
    public Classification(Intention intention, String searchQuery) {
        this.intention = intention == null ? Intention.DISCIPLINE : intention;
        this.searchQuery = searchQuery == null ? "" : searchQuery.trim();
    }

    /**
     * Returns the assistant that should answer.
     *
     * @return the routed intention
     */
    public Intention getIntention() {
        return intention;
    }

    /**
     * Returns the standalone text for the vector search.
     *
     * @return the search query, or an empty string when retrieval should use the student message
     */
    public String getSearchQuery() {
        return searchQuery;
    }
}
