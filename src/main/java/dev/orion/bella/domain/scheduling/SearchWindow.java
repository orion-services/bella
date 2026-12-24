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
package dev.orion.bella.domain.scheduling;

import java.time.Instant;

/**
 * The UTC interval inside which a proposed meeting may start.
 *
 * @author Rodrigo Prestes Machado
 */
public final class SearchWindow {

    /** Earliest allowed start, inclusive. */
    private final Instant from;

    /** Latest allowed start, exclusive. */
    private final Instant to;

    /**
     * Creates a window. {@code from} may be equal to or after {@code to} when nothing can be
     * offered.
     *
     * @param from inclusive earliest start
     * @param to   exclusive latest start
     */
    public SearchWindow(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("A janela de busca precisa de início e fim.");
        }
        this.from = from;
        this.to = to;
    }

    public Instant getFrom() {
        return from;
    }

    public Instant getTo() {
        return to;
    }

    /**
     * Tells whether this window still has room for a start instant.
     *
     * @return {@code true} when at least one instant could still be a start
     */
    public boolean isEmpty() {
        return !from.isBefore(to);
    }
}
