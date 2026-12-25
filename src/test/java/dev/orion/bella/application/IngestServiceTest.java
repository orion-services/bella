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
package dev.orion.bella.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import dev.orion.bella.domain.model.Document;
import dev.orion.bella.domain.model.RagCorpus;
import dev.orion.bella.domain.port.out.IngestPort;
import dev.orion.bella.domain.port.out.WebScraperPort;

/**
 * Unit tests for corpus assignment when {@link IngestService} scrapes URLs.
 *
 * @author Rodrigo Prestes Machado
 */
class IngestServiceTest {

    /**
     * Ensures a rebuild starts from an empty embedding store.
     */
    @Test
    void clear_delegatesToTheIngestPort() {
        RecordingIngest ingest = new RecordingIngest();
        IngestService service = new IngestService(ingest, new FixedScraper());

        service.clear();

        assertTrue(ingest.cleared);
    }

    /**
     * Ensures professor pages scraped for the course corpus keep that corpus on the stored document.
     */
    @Test
    void executeUrls_courseCorpus_stampsCourseOnScrapedDocuments() {
        RecordingIngest ingest = new RecordingIngest();
        IngestService service = new IngestService(ingest, new FixedScraper());

        service.executeUrls(List.of("https://rpmhub.dev/"), RagCorpus.COURSE);

        assertEquals(1, ingest.documents.size());
        assertEquals(RagCorpus.COURSE, ingest.documents.get(0).getCorpus());
        assertEquals("https://rpmhub.dev/", ingest.documents.get(0).getSource());
    }

    /**
     * Ensures a blank corpus falls back to the discipline corpus.
     */
    @Test
    void executeUrls_blankCorpus_defaultsToDiscipline() {
        RecordingIngest ingest = new RecordingIngest();
        IngestService service = new IngestService(ingest, new FixedScraper());

        service.executeUrls(List.of("https://cpw2.rpmhub.dev/"), "  ");

        assertEquals(RagCorpus.DISCIPLINE, ingest.documents.get(0).getCorpus());
    }

    /**
     * Ensures an empty URL list does not scrape or ingest.
     */
    @Test
    void executeUrls_emptyList_doesNothing() {
        RecordingIngest ingest = new RecordingIngest();
        IngestService service = new IngestService(ingest, new FixedScraper());

        service.executeUrls(List.of(), RagCorpus.COURSE);

        assertTrue(ingest.documents.isEmpty());
    }

    /** Records documents passed to the embedding store. */
    private static final class RecordingIngest implements IngestPort {
        private final List<Document> documents = new ArrayList<>();
        private boolean cleared;

        @Override
        public void clear() {
            cleared = true;
        }

        @Override
        public void ingestDocuments(String directoryPath) {
        }

        @Override
        public void ingestDocuments(List<Document> documents) {
            this.documents.addAll(documents);
        }
    }

    /** Returns a short scraped document for any URL. */
    private static final class FixedScraper implements WebScraperPort {
        @Override
        public Optional<Document> scrapeToDocument(String url) {
            return Optional.of(new Document("conteudo", url));
        }

        @Override
        public void clearMarkdownOutputDirIfEnabled() {
        }
    }
}
