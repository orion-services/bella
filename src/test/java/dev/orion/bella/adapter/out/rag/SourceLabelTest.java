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
package dev.orion.bella.adapter.out.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SourceLabel}.
 *
 * @author Rodrigo Prestes Machado
 */
class SourceLabelTest {

    /**
     * Ensures a numbered PPC section is written as "seção N — título".
     */
    @Test
    void format_ppcNumberedSection() {
        assertEquals("Fonte: PPC, seção 6.8.1 — Matriz Curricular.",
                SourceLabel.format("ppc-sistemas-para-internet.md", "6.8.1 Matriz Curricular"));
    }

    /**
     * Ensures the academic calendar gets a readable name and an unnumbered title.
     */
    @Test
    void format_calendarUnnumberedSection() {
        assertEquals("Fonte: Calendário Acadêmico — Janeiro de 2027.",
                SourceLabel.format("calendario.md", "Janeiro de 2027"));
    }

    /**
     * Ensures a URL source is kept as is, followed by the section title.
     */
    @Test
    void format_urlWithSection() {
        assertEquals("Fonte: https://cpw2.rpmhub.dev/web-storage/web-storage.html — Web Storage.",
                SourceLabel.format("https://cpw2.rpmhub.dev/web-storage/web-storage.html", "Web Storage"));
    }

    /**
     * Ensures a URL without section has no trailing period that could be copied as part of the link.
     */
    @Test
    void format_urlWithoutSection() {
        assertEquals("Fonte: https://cpw2.rpmhub.dev/a.html",
                SourceLabel.format("https://cpw2.rpmhub.dev/a.html", null));
    }

    /**
     * Ensures the passage text is kept after the source line.
     */
    @Test
    void withSource_prefixesTextWithSourceLine() {
        assertEquals("Fonte: PPC, seção 2 — Apresentação.\ncorpo",
                SourceLabel.withSource("corpo", "ppc.md", "2 Apresentação"));
    }

    /**
     * Ensures a passage with no source metadata is returned unchanged.
     */
    @Test
    void withSource_withoutSource_returnsTextUnchanged() {
        assertEquals("corpo", SourceLabel.withSource("corpo", null, null));
    }
}
