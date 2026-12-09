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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.orion.bella.adapter.out.rag.MarkdownSectionSplitter.Section;

/**
 * Unit tests for {@link MarkdownSectionSplitter}.
 *
 * @author Rodrigo Prestes Machado
 */
class MarkdownSectionSplitterTest {

    /**
     * Ensures numbered ATX headings start new sections with their title.
     */
    @Test
    void split_returnsOneSectionPerAtxHeading() {
        String text = "## 6.8 Organização\n\nTexto A\n\n#### 6.8.1 Matriz Curricular\n\nTexto B\n";

        List<Section> sections = MarkdownSectionSplitter.split(text);

        assertEquals(2, sections.size());
        assertEquals("6.8 Organização", sections.get(0).title());
        assertEquals("6.8.1 Matriz Curricular", sections.get(1).title());
        assertTrue(sections.get(1).text().startsWith("#### 6.8.1 Matriz Curricular"));
        assertTrue(sections.get(1).text().contains("Texto B"));
    }

    /**
     * Ensures setext headings, used by the scraped course pages, are recognised.
     */
    @Test
    void split_recognisesSetextHeadings() {
        String text = "Web Storage\n===========\n\nConteúdo 1\n\nlocalStorage\n------------\n\nConteúdo 2\n";

        List<Section> sections = MarkdownSectionSplitter.split(text);

        assertEquals(2, sections.size());
        assertEquals("Web Storage", sections.get(0).title());
        assertEquals("localStorage", sections.get(1).title());
        assertTrue(sections.get(1).text().contains("Conteúdo 2"));
    }

    /**
     * Ensures a trailing attribute block such as {#resumo} is not part of the section title.
     */
    @Test
    void split_stripsTrailingHeadingAttributes() {
        String text = "## Resumo {#resumo}\n\nConteúdo\n\nIntrodução {#intro}\n=========\n\nMais\n";

        List<Section> sections = MarkdownSectionSplitter.split(text);

        assertEquals("Resumo", sections.get(0).title());
        assertEquals("Introdução", sections.get(1).title());
    }

    /**
     * Ensures a comment inside a fenced code block is not taken as a heading.
     */
    @Test
    void split_ignoresHeadingsInsideCodeFences() {
        String text = "# Título\n\n```bash\n# comentário\nnpm install\n```\n";

        List<Section> sections = MarkdownSectionSplitter.split(text);

        assertEquals(1, sections.size());
        assertEquals("Título", sections.get(0).title());
    }

    /**
     * Ensures a heading with no body joins the next section instead of becoming an empty chunk.
     */
    @Test
    void split_mergesHeadingWithoutBodyIntoNextSection() {
        String text = "### 6.9 Programas\n\n#### Fundamentos da Computação\n\nEmenta do componente\n";

        List<Section> sections = MarkdownSectionSplitter.split(text);

        assertEquals(1, sections.size());
        assertEquals("Fundamentos da Computação", sections.get(0).title());
        assertTrue(sections.get(0).text().contains("### 6.9 Programas"));
    }

    /**
     * Ensures text without headings stays whole and keeps the original metadata untouched.
     */
    @Test
    void splitDocument_withoutHeadings_keepsMetadataWithoutSection() {
        Document document = Document.from("Só texto corrido.", Metadata.from("source", "a.md"));

        List<Document> result = MarkdownSectionSplitter.splitDocument(document);

        assertEquals(1, result.size());
        assertEquals("a.md", result.get(0).metadata().getString("source"));
        assertNull(result.get(0).metadata().getString(MarkdownSectionSplitter.SECTION_KEY));
    }

    /**
     * Ensures every section document carries the source, the corpus and its own section title.
     */
    @Test
    void splitDocument_copiesMetadataAndAddsSection() {
        Document document = Document.from("# A\n\ntexto a\n\n# B\n\ntexto b\n",
                Metadata.from("source", "ppc.md").put("corpus", "course"));

        List<Document> result = MarkdownSectionSplitter.splitDocument(document);

        assertEquals(2, result.size());
        assertEquals("ppc.md", result.get(1).metadata().getString("source"));
        assertEquals("course", result.get(1).metadata().getString("corpus"));
        assertEquals("A", result.get(0).metadata().getString(MarkdownSectionSplitter.SECTION_KEY));
        assertEquals("B", result.get(1).metadata().getString(MarkdownSectionSplitter.SECTION_KEY));
    }
}
