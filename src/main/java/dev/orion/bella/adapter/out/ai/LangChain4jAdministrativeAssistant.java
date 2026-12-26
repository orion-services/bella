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

import dev.orion.bella.adapter.MutinyReplyStreams;
import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.ReplySubscriber;
import dev.orion.bella.domain.port.out.AdministrativeAssistant;
import dev.orion.bella.domain.port.out.AssistantRejectedException;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * {@link AdministrativeAssistant} backed by the LangChain4j administrative AI service.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class LangChain4jAdministrativeAssistant implements AdministrativeAssistant {

    private final AdministrativeAgent administrativeAgent;

    /**
     * Creates the adapter.
     *
     * @param administrativeAgent LangChain4j AI service for administrative answers
     */
    @Inject
    public LangChain4jAdministrativeAssistant(AdministrativeAgent administrativeAgent) {
        this.administrativeAgent = administrativeAgent;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReplyStream answer(String memoryId, String currentDate, String context, String prompt) {
        try {
            Multi<String> stream = administrativeAgent.answer(memoryId, currentDate, context, prompt);
            return translatingGuardrail(MutinyReplyStreams.fromMulti(stream));
        } catch (RuntimeException exception) {
            if (LangChain4jTeacherAssistant.causedByInputGuardrail(exception)) {
                return ReplyStream.failed(new AssistantRejectedException(exception));
            }
            throw exception;
        }
    }

    private static ReplyStream translatingGuardrail(ReplyStream stream) {
        return subscriber -> stream.subscribe(new ReplySubscriber() {
            @Override
            public void onChunk(String chunk) {
                subscriber.onChunk(chunk);
            }

            @Override
            public void onComplete() {
                subscriber.onComplete();
            }

            @Override
            public void onError(Throwable error) {
                if (LangChain4jTeacherAssistant.causedByInputGuardrail(error)) {
                    subscriber.onError(new AssistantRejectedException(error));
                } else {
                    subscriber.onError(error);
                }
            }
        });
    }
}
