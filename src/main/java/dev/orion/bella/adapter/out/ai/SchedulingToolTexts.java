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
package dev.orion.bella.adapter.out.ai;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonArraySchema;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchemaElement;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;

/**
 * Model-facing scheduling texts loaded from the classpath.
 *
 * <p>The teacher system message stays in {@code prompts/teacher.md}. The office-hour
 * instructions and the tool descriptions live in their own files so they can change
 * without rewriting the programming tutor prompt.</p>
 *
 * @author Rodrigo Prestes Machado
 */
final class SchedulingToolTexts {

    /** Behavioral instructions appended to the teacher system message. */
    static final String INSTRUCTIONS = "prompts/scheduling.md";

    /** Tool and parameter descriptions shown to the model. */
    static final String TOOLS = "prompts/scheduling-tools.txt";

    private final Map<String, String> entries;

    private SchedulingToolTexts(Map<String, String> entries) {
        this.entries = entries;
    }

    /**
     * Loads the office-hour instructions.
     *
     * @return the markdown, never blank
     */
    static String instructions() {
        String text = read(INSTRUCTIONS).trim();
        if (text.isBlank()) {
            throw new IllegalStateException("Recurso vazio: " + INSTRUCTIONS);
        }
        return text;
    }

    /**
     * Loads the tool descriptions.
     *
     * @return the parsed texts
     */
    static SchedulingToolTexts tools() {
        return new SchedulingToolTexts(parse(read(TOOLS)));
    }

    /**
     * Returns the text for a tool or a parameter.
     *
     * @param key tool name, or {@code tool.parameter}
     * @return the text, never blank
     */
    String text(String key) {
        String value = entries.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Texto ausente em " + TOOLS + ": " + key);
        }
        return value;
    }

    /**
     * Keys present in the file, in declaration order.
     *
     * @return the keys
     */
    Set<String> keys() {
        return entries.keySet();
    }

    /**
     * Replaces the annotation descriptions with the texts from {@link #TOOLS}.
     *
     * @param specification schema built from the Java method
     * @return the same schema, with the file texts
     */
    ToolSpecification describe(ToolSpecification specification) {
        JsonObjectSchema parameters = specification.parameters();
        JsonObjectSchema.Builder params = JsonObjectSchema.builder();
        if (parameters != null && parameters.properties() != null) {
            parameters.properties().forEach((name, element) -> params.addProperty(name,
                    withDescription(element, text(specification.name() + "." + name))));
            if (parameters.required() != null) {
                params.required(parameters.required());
            }
        }
        return specification.toBuilder()
                .description(text(specification.name()))
                .parameters(params.build())
                .build();
    }

    /**
     * Parses the tool text file. Wrapped lines of a block are joined with a space.
     *
     * @param source file contents
     * @return keys mapped to their text
     */
    static Map<String, String> parse(String source) {
        Map<String, String> entries = new LinkedHashMap<>();
        String key = null;
        List<String> lines = new ArrayList<>();
        for (String raw : source.split("\\R", -1)) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (isHeader(line)) {
                store(entries, key, lines);
                key = line.substring(1, line.length() - 1);
                lines = new ArrayList<>();
                continue;
            }
            if (key == null) {
                throw new IllegalStateException("Linha fora de um bloco em " + TOOLS + ": " + line);
            }
            lines.add(line);
        }
        store(entries, key, lines);
        return Map.copyOf(entries);
    }

    private static JsonSchemaElement withDescription(JsonSchemaElement element, String description) {
        if (element instanceof JsonStringSchema) {
            return JsonStringSchema.builder().description(description).build();
        }
        if (element instanceof JsonBooleanSchema) {
            return JsonBooleanSchema.builder().description(description).build();
        }
        if (element instanceof JsonArraySchema array) {
            return JsonArraySchema.builder().description(description).items(array.items()).build();
        }
        throw new IllegalStateException("Parâmetro de agenda sem tipo conhecido: " + element.getClass().getName());
    }

    private static boolean isHeader(String line) {
        return line.startsWith("[") && line.endsWith("]") && line.length() > 2
                && !line.substring(1, line.length() - 1).contains("[");
    }

    private static void store(Map<String, String> entries, String key, List<String> lines) {
        if (key == null) {
            return;
        }
        if (lines.isEmpty()) {
            throw new IllegalStateException("Bloco vazio em " + TOOLS + ": " + key);
        }
        if (entries.containsKey(key)) {
            throw new IllegalStateException("Bloco repetido em " + TOOLS + ": " + key);
        }
        entries.put(key, String.join(" ", lines));
    }

    private static String read(String resource) {
        try (InputStream input = SchedulingToolTexts.class.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Recurso ausente: " + resource);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível ler " + resource, exception);
        }
    }
}
