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
package dev.orion.bella.adapter.in.rest.dto;

import java.util.Date;
import java.util.List;

import dev.orion.bella.domain.model.Chat;

/**
 * JSON shape of a conversation returned by the authenticated chat API.
 *
 * @author Rodrigo Prestes Machado
 */
public class ConversationResponse {

    /** Conversation identifier. */
    public String id;

    /** Conversation title. */
    public String title;

    /** Instant when the conversation started. */
    public Date startedAt;

    /** Messages in chronological order, when the conversation was loaded with them. */
    public List<MessageResponse> messages;

    /**
     * Maps a domain chat to the API shape.
     *
     * @param chat the conversation
     * @return the response DTO
     */
    public static ConversationResponse from(Chat chat) {
        ConversationResponse response = new ConversationResponse();
        response.id = chat.getId();
        response.title = chat.getTitle();
        response.startedAt = chat.getStartedAt();
        response.messages = chat.getMessages().stream().map(MessageResponse::from).toList();
        return response;
    }
}
