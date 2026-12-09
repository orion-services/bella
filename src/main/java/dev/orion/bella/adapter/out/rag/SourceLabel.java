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

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the {@code Fonte:} line placed before each retrieved passage, from the
 * {@code source} and {@code section} metadata saved at ingestion.
 *
 * @author Rodrigo Prestes Machado
 */
public final class SourceLabel {

    private static final Pattern NUMBERED_TITLE = Pattern.compile("^(\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$");

    private SourceLabel() {
    }

    /**
     * Formats the source line, for example {@code Fonte: PPC, seção 6.8.1 — Matriz Curricular.}
     *
     * @param source  file name or URL of the document, may be blank
     * @param section heading of the section, may be blank
     * @return the line, or an empty string when there is no source
     */
    public static String format(String source, String section) {
        String document = documentName(source);
        if (document.isEmpty()) {
            return "";
        }
        boolean url = isUrl(source);
        String title = section == null ? "" : section.trim();
        if (title.isEmpty()) {
            return url ? "Fonte: " + document : "Fonte: " + document + ".";
        }
        Matcher numbered = NUMBERED_TITLE.matcher(title);
        if (numbered.matches()) {
            return "Fonte: " + document + ", seção " + numbered.group(1) + " — " + numbered.group(2) + ".";
        }
        return "Fonte: " + document + " — " + title + ".";
    }

    /**
     * Puts the source line before the passage text.
     *
     * @param text    passage text
     * @param source  file name or URL of the document
     * @param section heading of the section
     * @return the passage prefixed with its source line, or the text alone without a source
     */
    public static String withSource(String text, String source, String section) {
        String line = format(source, section);
        return line.isEmpty() ? text : line + "\n" + text;
    }

    private static String documentName(String source) {
        if (source == null || source.isBlank()) {
            return "";
        }
        String value = source.trim();
        if (isUrl(value)) {
            return value;
        }
        String name = value.toLowerCase(Locale.ROOT);
        if (name.startsWith("ppc")) {
            return "PPC";
        }
        if (name.contains("calendario") || name.contains("calendário")) {
            return "Calendário Acadêmico";
        }
        return value;
    }

    private static boolean isUrl(String source) {
        if (source == null) {
            return false;
        }
        String value = source.trim().toLowerCase(Locale.ROOT);
        return value.startsWith("http://") || value.startsWith("https://");
    }
}
