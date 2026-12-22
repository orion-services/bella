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

/**
 * Domain model that represents a message sent by a user.
 *
 * @author Rodrigo Prestes Machado
 */
public class UserMessage extends Message {

    /**
     * User who sent the message.
     */
    private User user;

    /**
     * Channel that produced this message. Absent on messages stored before the
     * source was recorded.
     */
    private MessageSource source;

    /**
     * Returns the message author.
     *
     * @return the user who sent the message
     */
    public User getUser() {
        return user;
    }

    /**
     * Sets the message author.
     *
     * @param user the user who sent the message
     */
    public void setUser(User user) {
        this.user = user;
    }

    /**
     * Returns the channel that produced this message.
     *
     * @return the source, or {@code null} when it was not recorded
     */
    public MessageSource getSource() {
        return source;
    }

    /**
     * Sets the channel that produced this message.
     *
     * @param source the source to set
     */
    public void setSource(MessageSource source) {
        this.source = source;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getType() {
        return "USER";
    }

}
