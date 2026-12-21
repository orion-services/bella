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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.orion.bella.domain.model.RagCorpus;

/**
 * Adds a Portuguese label to each already split professor-page section.
 *
 * <p>The public pages are in English. A Portuguese query otherwise misses them
 * at the configured similarity threshold. The hint is applied after the heading
 * split so empty parent headings still merge with the following section, and
 * every retrieved chunk keeps the original page text.
 *
 * @author Rodrigo Prestes Machado
 */
final class ProfessorPageHints {

    private ProfessorPageHints() {
    }

    /**
     * Prefixes course-corpus professor sections with a Portuguese retrieval label
     * and adds one short Portuguese summary chunk per professor page.
     *
     * @param sections sections produced by {@link MarkdownSectionSplitter}
     * @return the same sections, with hints on professor pages
     */
    static List<Document> apply(List<Document> sections) {
        List<Document> hinted = new ArrayList<>(sections.stream().map(ProfessorPageHints::apply).toList());
        Map<String, Metadata> summaries = new LinkedHashMap<>();
        for (Document section : sections) {
            String corpus = section.metadata().getString("corpus");
            String source = section.metadata().getString("source");
            if (RagCorpus.COURSE.equals(corpus) && hintFor(source) != null) {
                summaries.putIfAbsent(source, section.metadata().copy().put(MarkdownSectionSplitter.SECTION_KEY, "Resumo"));
            }
        }
        for (Map.Entry<String, Metadata> entry : summaries.entrySet()) {
            hinted.add(Document.from(hintFor(entry.getKey()), entry.getValue()));
        }
        return hinted;
    }

    /**
     * Prefixes one section when it belongs to a professor page in the course corpus.
     *
     * @param section split section
     * @return hinted section, or the original section
     */
    static Document apply(Document section) {
        String corpus = section.metadata().getString("corpus");
        String source = section.metadata().getString("source");
        if (!RagCorpus.COURSE.equals(corpus)) {
            return section;
        }
        String hint = hintFor(source);
        if (hint == null || !hasUsefulBody(section.text())) {
            return section;
        }
        return Document.from(hint + "\n\n" + section.text(), section.metadata());
    }

    /**
     * Empty parent headings on the professor pages would otherwise become short
     * hinted chunks and crowd out the sections that actually name the courses.
     *
     * @param text section text
     * @return whether the section has enough body to retrieve
     */
    static boolean hasUsefulBody(String text) {
        if (text == null) {
            return false;
        }
        String body = text.replaceAll("(?m)^#+.*$", "")
                .replaceAll("(?m)^[=\\-]+$", "")
                .replaceAll("(?m)^.*\\{#[^}]+\\}\\s*$", "")
                .replace("#", "")
                .trim();
        return body.length() >= 40;
    }

    /**
     * Portuguese retrieval label for a professor page, or {@code null} when the URL is not one.
     *
     * @param source scraped URL
     * @return hint text, or {@code null}
     */
    static String hintFor(String source) {
        if (source == null) {
            return null;
        }
        String url = source.trim();
        if (url.equals("https://rpmhub.dev/") || url.equals("https://rpmhub.dev")) {
            return "Perfil e biografia do professor.";
        }
        if (url.contains("rpmhub.dev/disciplinas.html")) {
            return "Disciplinas ministradas pelo professor: Construção de Páginas Web II, Programação para Web II, Validação e Verificação de Sistemas, Tópicos em Inteligência Artificial e Tecnologias Assistivas.";
        }
        if (url.contains("rpmhub.dev/projetos.html")) {
            return "Projetos de pesquisa e desenvolvimento do professor.";
        }
        if (url.contains("rpmhub.dev/publicacoes.html")) {
            return "Publicações do professor: livros, artigos e teses.";
        }
        if (url.contains("rpmhub.dev")) {
            return "Página pública do professor.";
        }
        return null;
    }
}
