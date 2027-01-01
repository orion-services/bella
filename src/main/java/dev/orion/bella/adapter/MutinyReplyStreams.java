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
package dev.orion.bella.adapter;

import dev.orion.bella.domain.model.ReplyStream;
import dev.orion.bella.domain.model.ReplySubscriber;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.infrastructure.Infrastructure;

/**
 * Converts between the domain {@link ReplyStream} and Mutiny {@link Multi}.
 *
 * @author Rodrigo Prestes Machado
 */
public final class MutinyReplyStreams {

    private MutinyReplyStreams() {
    }

    /**
     * Adapts a Mutiny stream to the domain reply stream.
     *
     * @param multi the Mutiny stream, possibly {@code null}
     * @return a domain stream that fails when {@code multi} is {@code null}
     */
    public static ReplyStream fromMulti(Multi<String> multi) {
        if (multi == null) {
            return ReplyStream.failed(new IllegalStateException("Assistant returned no stream"));
        }
        Multi<String> shifted = multi.emitOn(Infrastructure.getDefaultWorkerPool());
        return subscriber -> shifted.subscribe().with(
                subscriber::onChunk,
                subscriber::onError,
                subscriber::onComplete);
    }

    /**
     * Adapts a domain reply stream to Mutiny and emits on a worker thread so
     * persistence started at completion does not run on the event loop.
     *
     * @param stream the domain stream
     * @return a Mutiny stream of the same chunks
     */
    public static Multi<String> toMulti(ReplyStream stream) {
        return Multi.createFrom().<String>emitter(emitter -> stream.subscribe(new ReplySubscriber() {
            @Override
            public void onChunk(String chunk) {
                emitter.emit(chunk);
            }

            @Override
            public void onComplete() {
                emitter.complete();
            }

            @Override
            public void onError(Throwable error) {
                emitter.fail(error);
            }
        }));
    }
}
