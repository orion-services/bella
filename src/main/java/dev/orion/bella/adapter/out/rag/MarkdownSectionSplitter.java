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

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits a Markdown document into sections, one per heading, so every chunk can
 * carry the title of the section it came from as the {@code section} metadata.
 *
 * <p>Recognises ATX headings ({@code #} to {@code ######}) and setext headings
 * (a line followed by {@code ===} or {@code ---}), which is what the scraped course
 * pages use. Headings inside fenced code blocks are ignored. The text of each section
 * is an unchanged slice of the original, heading included.
 *
 * @author Rodrigo Prestes Machado
 */
public final class MarkdownSectionSplitter {

    /** Metadata key that holds the heading of the section a chunk belongs to. */
    public static final String SECTION_KEY = "section";

    private static final Pattern ATX_HEADING = Pattern.compile("^ {0,3}#{1,6}\\s+(.+?)\\s*#*\\s*$");
    private static final Pattern HEADING_ATTRIBUTES = Pattern.compile("\\s*\\{[^{}]*\\}\\s*$");
    private static final Pattern SETEXT_UNDERLINE = Pattern.compile("^ {0,3}(=+|-+)\\s*$");
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(```|~~~).*$");

    private MarkdownSectionSplitter() {
    }

    /**
     * A slice of a Markdown document under one heading.
     *
     * @param title heading text without markers, or {@code null} before the first heading
     * @param text  the slice of the original text, heading line(s) included
     */
    public record Section(String title, String text) {
    }

    /**
     * Splits the text into sections. A heading with no body is merged into the next section.
     *
     * @param markdown the full document text
     * @return the sections in document order; empty when the text is blank
     */
    public static List<Section> split(String markdown) {
        List<Section> sections = new ArrayList<>();
        if (markdown == null || markdown.isBlank()) {
            return sections;
        }
        String[] lines = markdown.split("\n", -1);
        StringBuilder current = new StringBuilder();
        String currentTitle = null;
        boolean currentHasBody = false;
        boolean inFence = false;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (FENCE.matcher(line).matches()) {
                inFence = !inFence;
            }
            String title = null;
            int headingLines = 1;
            if (!inFence) {
                title = atxTitle(line);
                if (title == null && i + 1 < lines.length && isSetextHeading(line, lines[i + 1])) {
                    title = cleanTitle(line.trim());
                    headingLines = 2;
                }
            }

            if (title != null) {
                if (currentHasBody) {
                    sections.add(new Section(currentTitle, current.toString()));
                    current = new StringBuilder();
                    currentHasBody = false;
                } else if (!current.isEmpty()) {
                    // The previous heading had no body: keep its line with this section.
                    current.append('\n');
                }
                currentTitle = title;
                for (int k = 0; k < headingLines; k++) {
                    current.append(lines[i + k]);
                    if (k < headingLines - 1) {
                        current.append('\n');
                    }
                }
                i += headingLines - 1;
                current.append('\n');
            } else {
                current.append(line);
                if (i < lines.length - 1) {
                    current.append('\n');
                }
                if (!line.isBlank()) {
                    currentHasBody = true;
                }
            }
        }
        if (!current.toString().isBlank()) {
            sections.add(new Section(currentTitle, current.toString()));
        }
        return sections;
    }

    /**
     * Splits a document into one document per section, each with a copy of the original
     * metadata plus {@link #SECTION_KEY} when the section has a heading.
     *
     * @param document the document to split
     * @return the section documents; the original document when it has no headings
     */
    public static List<Document> splitDocument(Document document) {
        List<Section> sections = split(document.text());
        if (sections.isEmpty()) {
            return List.of(document);
        }
        List<Document> documents = new ArrayList<>(sections.size());
        for (Section section : sections) {
            Metadata metadata = document.metadata().copy();
            if (section.title() != null && !section.title().isBlank()) {
                metadata.put(SECTION_KEY, section.title());
            }
            documents.add(Document.from(section.text(), metadata));
        }
        return documents;
    }

    /**
     * Splits every document into sections.
     *
     * @param documents the documents to split
     * @return the section documents of all inputs, in order
     */
    public static List<Document> splitAll(List<Document> documents) {
        List<Document> result = new ArrayList<>();
        for (Document document : documents) {
            result.addAll(splitDocument(document));
        }
        return result;
    }

    private static String atxTitle(String line) {
        Matcher matcher = ATX_HEADING.matcher(line);
        return matcher.matches() ? cleanTitle(matcher.group(1)) : null;
    }

    /**
     * Drops a trailing attribute block such as {@code {#resumo}}, which the scraped pages
     * keep on headings and which would otherwise show up in the source line.
     */
    private static String cleanTitle(String title) {
        return HEADING_ATTRIBUTES.matcher(title).replaceFirst("").trim();
    }

    private static boolean isSetextHeading(String line, String next) {
        if (line.isBlank() || line.length() > 160 || !SETEXT_UNDERLINE.matcher(next).matches()) {
            return false;
        }
        String trimmed = line.trim();
        return !(trimmed.startsWith("|") || trimmed.startsWith("-") || trimmed.startsWith("*")
                || trimmed.startsWith(">") || trimmed.startsWith("#") || FENCE.matcher(line).matches());
    }
}
