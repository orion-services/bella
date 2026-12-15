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

import java.time.Instant;
import java.util.Objects;

/**
 * A free meeting interval stored in UTC. Display converts it to the configured time zone.
 *
 * @author Rodrigo Prestes Machado
 */
public final class TimeSlot {

    /** Inclusive start, in UTC. */
    private final Instant start;

    /** Exclusive end, in UTC. */
    private final Instant end;

    /**
     * Creates a slot. The start must be strictly before the end.
     *
     * @param start inclusive UTC start
     * @param end   exclusive UTC end
     */
    public TimeSlot(Instant start, Instant end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("Um horário livre precisa ter início antes do fim.");
        }
        this.start = start;
        this.end = end;
    }

    public Instant getStart() {
        return start;
    }

    public Instant getEnd() {
        return end;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TimeSlot slot)) {
            return false;
        }
        return start.equals(slot.start) && end.equals(slot.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }
}
