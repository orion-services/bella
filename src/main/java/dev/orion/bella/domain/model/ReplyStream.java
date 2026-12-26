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
package dev.orion.bella.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Framework-free stream of assistant reply chunks.
 *
 * <p>Adapters convert this type to the transport they use. Callers that need the
 * whole reply, such as WhatsApp, wait with {@link #collect()}.</p>
 *
 * @author Rodrigo Prestes Machado
 */
@FunctionalInterface
public interface ReplyStream {

    /** Maximum time {@link #collect()} waits for the stream to finish. */
    long COLLECT_TIMEOUT_SECONDS = 120;

    /**
     * Starts emitting chunks to the given subscriber.
     *
     * @param subscriber observer of chunks, completion and failure
     */
    void subscribe(ReplySubscriber subscriber);

    /**
     * Creates a stream that emits the given chunks and then completes.
     *
     * @param chunks chunks to emit, in order
     * @return a finite stream
     */
    static ReplyStream of(String... chunks) {
        return of(chunks == null ? List.of() : List.of(chunks));
    }

    /**
     * Creates a stream that emits the given chunks and then completes.
     *
     * @param chunks chunks to emit, in order
     * @return a finite stream
     */
    static ReplyStream of(List<String> chunks) {
        List<String> copy = chunks == null ? List.of() : List.copyOf(chunks);
        return subscriber -> {
            for (String chunk : copy) {
                subscriber.onChunk(chunk);
            }
            subscriber.onComplete();
        };
    }

    /**
     * Creates a stream that fails immediately.
     *
     * @param error the failure
     * @return a failed stream
     */
    static ReplyStream failed(Throwable error) {
        return subscriber -> subscriber.onError(error);
    }

    /**
     * Collects every chunk into a list, waiting until the stream completes.
     *
     * @return the emitted chunks, in order
     */
    default List<String> collectChunks() {
        List<String> chunks = new ArrayList<>();
        await(chunks, null);
        return List.copyOf(chunks);
    }

    /**
     * Collects the whole reply as a single string, waiting until the stream completes.
     *
     * @return the concatenated chunks
     */
    default String collect() {
        StringBuilder buffer = new StringBuilder();
        await(null, buffer);
        return buffer.toString();
    }

    private void await(List<String> chunks, StringBuilder buffer) {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        subscribe(new ReplySubscriber() {
            @Override
            public void onChunk(String chunk) {
                String value = chunk == null ? "" : chunk;
                if (chunks != null) {
                    chunks.add(value);
                }
                if (buffer != null) {
                    buffer.append(value);
                }
            }

            @Override
            public void onComplete() {
                done.countDown();
            }

            @Override
            public void onError(Throwable failure) {
                error.set(failure);
                done.countDown();
            }
        });
        try {
            if (!done.await(COLLECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for the assistant reply");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the assistant reply", interrupted);
        }
        Throwable failure = error.get();
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure != null) {
            throw new RuntimeException(failure);
        }
    }
}
