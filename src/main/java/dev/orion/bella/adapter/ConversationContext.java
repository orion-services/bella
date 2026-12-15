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

/**
 * Chat id of the conversation whose tool is executing on this thread.
 *
 * <p>The scheduling tool sets it before calling a use case, on the same thread that runs the tool.
 *
 * @author Rodrigo Prestes Machado
 */
public final class ConversationContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private ConversationContext() {
    }

    /**
     * Sets the chat id bound to the current thread.
     *
     * @param chatId conversation id, or {@code null} to clear it
     */
    public static void set(String chatId) {
        if (chatId == null || chatId.isBlank()) {
            CURRENT.remove();
        } else {
            CURRENT.set(chatId);
        }
    }

    /**
     * Reads the chat id bound to the current thread.
     *
     * @return the id set for this thread, or {@code null}
     */
    public static String current() {
        return CURRENT.get();
    }

    /**
     * Drops the chat id set for this thread.
     */
    public static void clear() {
        CURRENT.remove();
    }
}
