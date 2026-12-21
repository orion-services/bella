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

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import io.quarkiverse.langchain4j.RegisterAiService;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * LangChain4j AI service that answers administrative questions about the course
 * (PPC, academic calendar, rules) and questions about professor Rodrigo Prestes
 * Machado from his public pages, sharing conversational memory with the teacher agent.
 *
 * @author Rodrigo Prestes Machado
 */
@RegisterAiService(modelName = "simple")
@ApplicationScoped
public interface AdministrativeAgent {

    /**
     * Streams a reply grounded in institutional documents.
     * {@link PromptInjectionGuard} runs before the model.
     *
     * @param memoryId    same conversation id used by {@link TeacherAgent}, so follow-up
     *                    turns stay in one memory
     * @param currentDate today's date (and weekday), in Brazil's timezone, so the model can
     *                    resolve relative references like "próximo semestre" or "essa semana"
     * @param context     passages retrieved from the course corpus (may be empty)
     * @param prompt      the student message
     * @return a multi that emits the response chunks
     */
    @SystemMessage(fromResource = "/prompts/administrative.md")
    @UserMessage("Data atual: {currentDate}\n\nContexto: {context}\n\nMensagem do estudante: {prompt}")
    @InputGuardrails(PromptInjectionGuard.class)
    Multi<String> answer(@MemoryId String memoryId, String currentDate, String context, String prompt);
}
