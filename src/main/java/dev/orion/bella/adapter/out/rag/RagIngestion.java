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

import dev.langchain4j.data.document.BlankDocumentException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.HuggingFaceTokenCountEstimator;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.orion.bella.domain.model.RagCorpus;
import dev.orion.bella.domain.port.out.IngestPort;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.langchain4j.data.document.splitter.DocumentSplitters.recursive;

/**
 * Implementation of the {@link IngestPort} port using LangChain4j, backed by the
 * pgvector-based {@link EmbeddingStore} and the configured embedding model.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class RagIngestion implements IngestPort {

    /**
     * Maximum chunk size in tokens. Keeps a section's explanation and a code
     * example in the same chunk. text-embedding-3-small accepts up to 8191 tokens.
     */
    private static final int MAX_SEGMENT_SIZE_IN_TOKENS = 1000;

    /** Overlap between consecutive chunks of the same section, about 15 percent. */
    private static final int MAX_OVERLAP_SIZE_IN_TOKENS = 150;

    /** LangChain4j store that holds vectorised text segments. */
    private final EmbeddingStore<TextSegment> embeddingStore;
    /** Model used to vectorise chunks before persisting them into the store. */
    private final EmbeddingModel embeddingModel;
    /** Service used to extract text from PDF documents before ingestion. */
    private final PDFExtractor pdfService;

    /**
     * Creates a RagIngestion with all required collaborators.
     *
     * @param embeddingStore      LangChain4j store holding vectorised text segments
     * @param embeddingModel      model used to embed chunks before persisting them
     * @param pdfExtractorService service used to extract text from PDFs before ingestion
     */
    @Inject
    public RagIngestion(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel,
            PDFExtractor pdfExtractorService) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
        this.pdfService = pdfExtractorService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear() {
        embeddingStore.removeAll();
        Log.info("Embedding store cleared");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void ingestDocuments(String directoryPath) {
        try {
            List<Document> documents = new ArrayList<>();
            Path dirPath = Path.of(directoryPath);

            try (var files = Files.walk(dirPath)) {
                files.filter(Files::isRegularFile)
                        .filter(file -> !file.getFileName().toString().startsWith("."))
                        .forEach(file -> {
                            String corpus = corpusFor(file);
                            if (pdfService.isPdfFile(file)) {
                                String extractedText = pdfService.extractText(file);
                                if (!extractedText.isEmpty()) {
                                    documents.add(Document.from(extractedText, corpusMetadata(file, corpus)));
                                    Log.info("PDF processed: " + file.getFileName() + " (" + corpus + ")");
                                }
                            } else {
                                try {
                                    Document fileDoc = FileSystemDocumentLoader.loadDocument(file);
                                    fileDoc.metadata().put("corpus", corpus);
                                    fileDoc.metadata().put("source", file.getFileName().toString());
                                    documents.add(fileDoc);
                                    Log.info("File processed: " + file.getFileName() + " (" + corpus + ")");
                                } catch (BlankDocumentException e) {
                                    Log.warn("Skipping blank file: " + file.getFileName());
                                }
                            }
                        });
            }

            Log.info("📂 Total filesystem documents loaded from directory '"
                    + directoryPath + "': " + documents.size());

            if (documents.isEmpty()) {
                Log.info("📭 No valid documents found to ingest, skipping ingestion.");
                return;
            }

            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    .embeddingStore(embeddingStore)
                    .embeddingModel(embeddingModel)
                    .documentSplitter(documentSplitter())
                    .build();

            ingestor.ingest(MarkdownSectionSplitter.splitAll(documents));
            Log.info("Ingestion completed successfully!");

        } catch (IOException e) {
            Log.error("Error processing directory: " + directoryPath, e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void ingestDocuments(List<dev.orion.bella.domain.model.Document> documents) {
        if (documents == null || documents.isEmpty()) {
            Log.info("📭 No documents to ingest.");
            return;
        }
        List<Document> langChainDocs = documents.stream()
                .map(document -> Document.from(document.getText(),
                        Metadata.from("source", document.getSource()).put("corpus", document.getCorpus())))
                .toList();
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .documentSplitter(documentSplitter())
                .build();
        ingestor.ingest(ProfessorPageHints.apply(MarkdownSectionSplitter.splitAll(langChainDocs)));
        Log.info("✅ Ingestion of " + documents.size() + " document(s) completed successfully!");
    }

    /**
     * Recursive splitter sized for the OpenAI embedding model used in dev and prod.
     *
     * @return the splitter applied after the Markdown section split
     */
    private static DocumentSplitter documentSplitter() {
        return recursive(MAX_SEGMENT_SIZE_IN_TOKENS, MAX_OVERLAP_SIZE_IN_TOKENS,
                new HuggingFaceTokenCountEstimator());
    }

    /**
     * Assigns a file to the course corpus when its name or parent folder marks it
     * as an institutional document. Everything else stays with the discipline.
     *
     * @param file the document being ingested
     * @return {@link RagCorpus#COURSE} or {@link RagCorpus#DISCIPLINE}
     */
    static String corpusFor(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        String parent = file.getParent() != null && file.getParent().getFileName() != null
                ? file.getParent().getFileName().toString().toLowerCase(Locale.ROOT)
                : "";
        if (parent.equals("course") || parent.equals("curso") || parent.equals("administrativo")
                || name.startsWith("ppc")
                || name.contains("calendario")
                || name.contains("calendário")) {
            return RagCorpus.COURSE;
        }
        return RagCorpus.DISCIPLINE;
    }

    private static Metadata corpusMetadata(Path file, String corpus) {
        return Metadata.from("source", file.getFileName().toString()).put("corpus", corpus);
    }
}
