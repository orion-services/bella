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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.orion.bella.domain.model.RagCorpus;

/**
 * Unit tests for Portuguese retrieval labels on professor-page sections.
 *
 * @author Rodrigo Prestes Machado
 */
class ProfessorPageHintsTest {

    /**
     * Ensures a publications section keeps the original English text and gains a Portuguese label.
     */
    @Test
    void apply_publicationsSection_prefixesPortugueseHint() {
        Document section = Document.from(
                "Books\n--------------\nBERTAGNOLLI, Sílvia de Castro; MACHADO, Rodrigo Prestes. Research in Informatics in Education.",
                Metadata.from("source", "https://rpmhub.dev/publicacoes.html")
                        .put("corpus", RagCorpus.COURSE)
                        .put("section", "Books"));

        Document hinted = ProfessorPageHints.apply(section);

        assertTrue(hinted.text().startsWith("Publicações do professor: livros, artigos e teses."));
        assertTrue(hinted.text().contains("BERTAGNOLLI"));
        assertEquals("Books", hinted.metadata().getString("section"));
    }

    /**
     * Ensures discipline pages stay unchanged.
     */
    @Test
    void apply_disciplineSection_leavesTextUnchanged() {
        Document section = Document.from(
                "JWT",
                Metadata.from("source", "https://pw2.rpmhub.dev/topicos/jwt/jwt.html")
                        .put("corpus", RagCorpus.DISCIPLINE));

        assertEquals("JWT", ProfessorPageHints.apply(section).text());
    }

    /**
     * Ensures a heading-only parent section is left without a hint.
     */
    @Test
    void apply_headingOnlySection_leavesTextUnchanged() {
        Document section = Document.from(
                "Technologist in Internet Systems {#technologist-in-internet-systems}\n--------------------------------------------------------------------\n\n#",
                Metadata.from("source", "https://rpmhub.dev/disciplinas.html")
                        .put("corpus", RagCorpus.COURSE)
                        .put("section", "Technologist in Internet Systems"));

        assertEquals(section.text(), ProfessorPageHints.apply(section).text());
    }

    /**
     * Ensures each professor page also gets a short Portuguese summary chunk.
     */
    @Test
    void apply_disciplinasSections_addsPortugueseSummaryChunk() {
        Document section = Document.from(
                "Courses at IFRS\n================\nThis page lists some courses offered at IFRS in Porto Alegre.",
                Metadata.from("source", "https://rpmhub.dev/disciplinas.html")
                        .put("corpus", RagCorpus.COURSE)
                        .put("section", "Courses at IFRS"));

        List<Document> hinted = ProfessorPageHints.apply(List.of(section));

        assertEquals(2, hinted.size());
        assertTrue(hinted.get(1).text().contains("Construção de Páginas Web II"));
        assertEquals("Resumo", hinted.get(1).metadata().getString("section"));
    }
}
