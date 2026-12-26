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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.comparison.IsEqualTo;
import dev.orion.bella.domain.model.RagQuery;
import dev.orion.bella.domain.model.RagResponse;
import dev.orion.bella.domain.port.out.EmbeddingRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Implementation of the {@link EmbeddingRepository} port using LangChain4j, backed by the
 * pgvector-based {@link EmbeddingStore} and the configured embedding model.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class RagRetriever implements EmbeddingRepository {

    /** LangChain4j store that holds vectorised text segments. */
    private final EmbeddingStore<TextSegment> embeddingStore;
    /** Model used to vectorise queries before similarity search. */
    private final EmbeddingModel embeddingModel;

    /**
     * Creates a RagRetriever with all required collaborators.
     *
     * @param embeddingStore LangChain4j store holding vectorised text segments
     * @param embeddingModel model used to embed queries before similarity search
     */
    @Inject
    public RagRetriever(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public RagResponse searchChunks(RagQuery query) {
        int maxResults = Math.max(query.getMaxResults(), 0);
        // Fetch extra hits so duplicated chunks do not consume the unique-result budget.
        int fetchLimit = Math.max(maxResults * 2, maxResults);
        EmbeddingSearchRequest.EmbeddingSearchRequestBuilder requestBuilder = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingModel.embed(query.getQuery()).content())
                .minScore(query.getMinScore())
                .maxResults(fetchLimit);
        if (query.getCorpus() != null && !query.getCorpus().isBlank()) {
            requestBuilder.filter(new IsEqualTo("corpus", query.getCorpus()));
        }
        EmbeddingSearchRequest searchRequest = requestBuilder.build();

        var matches = embeddingStore.search(searchRequest).matches();
        List<String> ranked = matches.stream()
                .map(match -> SourceLabel.withSource(
                        match.embedded().text(),
                        match.embedded().metadata().getString("source"),
                        match.embedded().metadata().getString(MarkdownSectionSplitter.SECTION_KEY)))
                .toList();
        List<String> contexts = uniqueContexts(ranked, maxResults);

        double score = matches.isEmpty() ? 0.0 : matches.get(0).score();

        return new RagResponse(query.getQuery(), contexts, score);
    }

    /**
     * Keeps the first occurrence of each passage, in rank order, up to {@code maxResults}.
     *
     * @param contexts   retrieved passages, best match first
     * @param maxResults maximum number of unique passages to keep
     * @return unique passages, still best match first
     */
    static List<String> uniqueContexts(List<String> contexts, int maxResults) {
        if (contexts == null || contexts.isEmpty() || maxResults <= 0) {
            return List.of();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> unique = new ArrayList<>();
        for (String context : contexts) {
            if (context == null || !seen.add(context)) {
                continue;
            }
            unique.add(context);
            if (unique.size() == maxResults) {
                break;
            }
        }
        return unique;
    }
}
