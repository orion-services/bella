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

import java.time.LocalTime;

/**
 * A daily interval, in local time, during which a meeting may start and end.
 *
 * @author Rodrigo Prestes Machado
 */
public final class TimeWindow {

    /** Inclusive start of the window. */
    private final LocalTime start;

    /** Exclusive end of the window: a meeting must finish at or before this time. */
    private final LocalTime end;

    /**
     * Creates a window. The start must be strictly before the end (no overnight windows).
     *
     * @param start inclusive local start
     * @param end   exclusive local end
     */
    public TimeWindow(LocalTime start, LocalTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "scheduling.available-hours possui uma janela inválida. Use intervalos "
                            + "HH:mm-HH:mm com início antes do fim.");
        }
        this.start = start;
        this.end = end;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }
}
