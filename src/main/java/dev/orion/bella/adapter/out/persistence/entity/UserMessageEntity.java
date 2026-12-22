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
package dev.orion.bella.adapter.out.persistence.entity;

import dev.orion.bella.domain.model.MessageSource;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * JPA entity that persists a user message inside a chat.
 *
 * <p>The message author's phone number is not duplicated here; it is
 * inherited from the owning {@link ChatEntity#getPhoneNumber()}. The
 * {@code source} column lives on the shared {@code message} table and stays
 * null on agent replies.</p>
 *
 * @author Rodrigo Prestes Machado
 */
@Entity
@DiscriminatorValue("USER")
public class UserMessageEntity extends MessageEntity {

    /**
     * Channel that produced the student message. Null for messages stored
     * before the source was recorded.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "source", length = 16)
    private MessageSource source;

    /**
     * Returns the channel that produced the student message.
     *
     * @return the source, or {@code null} when it was not recorded
     */
    public MessageSource getSource() {
        return source;
    }

    /**
     * Sets the channel that produced the student message.
     *
     * @param source the source to set
     */
    public void setSource(MessageSource source) {
        this.source = source;
    }

}
