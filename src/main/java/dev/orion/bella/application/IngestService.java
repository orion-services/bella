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

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.Document;
import dev.orion.bella.domain.model.RagCorpus;
import dev.orion.bella.domain.port.in.IngestDocumentsPort;
import dev.orion.bella.domain.port.out.IngestPort;
import dev.orion.bella.domain.port.out.WebScraperPort;

/**
 * Application service for ingesting local documents and scraped URLs into the embedding
 * repository.
 *
 * <p>Plain Java — instantiated by the Composition Root
 * ({@code dev.orion.bella.adapter.config.ApplicationBeans}).
 *
 * @author Rodrigo Prestes Machado
 */
public class IngestService implements IngestDocumentsPort {

    private static final Logger LOG = Logger.getLogger(IngestService.class.getName());

    /** Repository used to store embedded document chunks in the vector store. */
    private final IngestPort ingestPort;

    /** Port used to fetch and convert URLs to Markdown documents before ingestion. */
    private final WebScraperPort webScraperPort;

    /**
     * Creates an IngestService with the given ingestion and scraping ports.
     *
     * @param ingestPort     repository for document ingestion and storage
     * @param webScraperPort port used to scrape URLs into ingestible documents
     */
    public IngestService(IngestPort ingestPort, WebScraperPort webScraperPort) {
        this.ingestPort = ingestPort;
        this.webScraperPort = webScraperPort;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear() {
        try {
            ingestPort.clear();
            LOG.info("Embedding store cleared before ingestion");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error clearing the embedding store", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void execute(String documentsPath) {
        try {
            ingestPort.ingestDocuments(documentsPath);
            LOG.info("Base documents from '" + documentsPath + "' ingested successfully");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error ingesting documents", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void executeUrls(List<String> urls, String corpus) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        String targetCorpus = (corpus == null || corpus.isBlank()) ? RagCorpus.DISCIPLINE : corpus;
        webScraperPort.clearMarkdownOutputDirIfEnabled();

        List<Document> documents = new ArrayList<>();
        for (String url : urls) {
            webScraperPort.scrapeToDocument(url).ifPresent(scraped ->
                    documents.add(new Document(scraped.getText(), scraped.getSource(), targetCorpus)));
        }

        try {
            ingestPort.ingestDocuments(documents);
            LOG.info("Scraped documents from " + documents.size() + "/" + urls.size()
                    + " URL(s) ingested successfully (" + targetCorpus + ")");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error ingesting scraped URLs", e);
        }
    }
}
