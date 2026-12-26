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

import dev.orion.bella.domain.model.AgentKind;
import dev.orion.bella.domain.model.AgentMessage;
import dev.orion.bella.domain.model.Message;
import dev.orion.bella.domain.model.UserMessage;

/**
 * JSON shape of one persisted chat message.
 *
 * @author Rodrigo Prestes Machado
 */
public class MessageResponse {

    /** {@code USER} or {@code AGENT}. */
    public String type;

    /** Message text. */
    public String message;

    /** Creation timestamp. */
    public Date timestamp;

    /** Whether the student copied an agent reply. */
    public Boolean copied;

    /** Whether the student liked an agent reply. */
    public Boolean liked;

    /** Assistant that produced an agent reply. */
    public AgentKind agent;

    /** Whether a skill took part in an agent reply. */
    public Boolean skillActivated;

    /** Channel that produced a user message. */
    public String source;

    /**
     * Maps a domain message to the API shape used by the website and VS Code.
     *
     * @param message the domain message
     * @return the response DTO
     */
    public static MessageResponse from(Message message) {
        MessageResponse response = new MessageResponse();
        response.type = message.getType();
        response.message = message.getMessage();
        response.timestamp = message.getTimestamp();
        if (message instanceof AgentMessage agentMessage) {
            response.copied = agentMessage.isCopied();
            response.liked = agentMessage.isLiked();
            response.agent = agentMessage.getAgent();
            response.skillActivated = agentMessage.isSkillActivated();
        }
        if (message instanceof UserMessage userMessage && userMessage.getSource() != null) {
            response.source = userMessage.getSource().name();
        }
        return response;
    }
}
