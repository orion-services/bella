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

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for unique passage selection in {@link RagRetriever}.
 *
 * @author Rodrigo Prestes Machado
 */
class RagRetrieverTest {

    /**
     * Ensures duplicated hits keep the first occurrence and still fill the unique budget.
     */
    @Test
    void uniqueContexts_dropsDuplicatesAndKeepsRankOrder() {
        List<String> unique = RagRetriever.uniqueContexts(
                List.of("anexo", "anexo", "resumo", "resumo", "terceiro semestre", "redes"), 4);

        assertEquals(List.of("anexo", "resumo", "terceiro semestre", "redes"), unique);
    }

    /**
     * Ensures a blank or empty result stays empty.
     */
    @Test
    void uniqueContexts_emptyInput_returnsEmpty() {
        assertEquals(List.of(), RagRetriever.uniqueContexts(List.of(), 4));
        assertEquals(List.of(), RagRetriever.uniqueContexts(null, 4));
    }
}
