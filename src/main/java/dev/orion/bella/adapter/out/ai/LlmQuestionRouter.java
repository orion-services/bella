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

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.orion.bella.domain.model.Classification;
import dev.orion.bella.domain.model.Intention;
import dev.orion.bella.domain.port.out.QuestionRouter;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Classifies student messages with the chat model and falls back to the teacher agent
 * when the label is missing or the call fails.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class LlmQuestionRouter implements QuestionRouter {

    /**
     * First line of the model output: an optional fence or punctuation, the label,
     * then an optional same-line query.
     */
    private static final Pattern LABEL_LINE = Pattern.compile(
            "(?i)^[^A-Za-z]*(COURSE|DISCIPLINE)\\b[:\\s,.;-]*(.*)$");

    private final IntentClassifier intentClassifier;

    /**
     * Creates the router with the stateless classifier.
     *
     * @param intentClassifier AI service that returns the label and a search query
     */
    @Inject
    public LlmQuestionRouter(IntentClassifier intentClassifier) {
        this.intentClassifier = intentClassifier;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Classification classify(String question) {
        if (question == null || question.isBlank()) {
            return new Classification(Intention.DISCIPLINE, "");
        }
        try {
            Classification classification = parse(intentClassifier.classify(question));
            Log.info("Question routed to " + classification.getIntention()
                    + (classification.getSearchQuery().isBlank()
                            ? ""
                            : " with query \"" + classification.getSearchQuery() + "\""));
            return classification;
        } catch (RuntimeException e) {
            Log.warn("Question routing failed; falling back to the teacher agent", e);
            return new Classification(Intention.DISCIPLINE, "");
        }
    }

    /**
     * Maps the model output to an intent and a search query.
     *
     * <p>The first line carries the label. A second line is the standalone query.
     * When the model puts the query on the same line as the label, that remainder
     * is used. A missing or blank query leaves retrieval on the student message.
     * Anything that does not start with {@code COURSE} stays with the teacher agent.</p>
     *
     * @param raw the classifier output, possibly with extra whitespace
     * @return the parsed classification
     */
    static Classification parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new Classification(Intention.DISCIPLINE, "");
        }
        String text = unwrapFence(raw.trim());
        String[] lines = text.split("\\R", 2);
        String firstLine = lines[0].trim();
        Matcher label = LABEL_LINE.matcher(firstLine);
        boolean labeled = label.matches();
        Intention intention = labeled && label.group(1).toUpperCase(Locale.ROOT).equals("COURSE")
                ? Intention.COURSE
                : Intention.DISCIPLINE;
        String query = lines.length > 1 ? lines[1] : "";
        if (query.isBlank() && labeled) {
            query = label.group(2);
        }
        return new Classification(intention, query.replaceAll("\\s+", " "));
    }

    /**
     * Drops a single surrounding Markdown fence, which some models add around a short answer.
     *
     * @param text the trimmed model output
     * @return the text inside the fence, or the original text
     */
    private static String unwrapFence(String text) {
        if (!text.startsWith("```")) {
            return text;
        }
        String withoutOpen = text.replaceFirst("^```[A-Za-z]*\\R?", "");
        return withoutOpen.replaceFirst("\\R?```\\s*$", "").trim();
    }
}
