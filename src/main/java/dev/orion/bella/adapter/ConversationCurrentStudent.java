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

import java.util.Optional;

import dev.orion.bella.domain.model.Chat;
import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.port.out.CurrentStudent;
import dev.orion.bella.domain.port.out.Repository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Reads the student bound to the thread that is running the current scheduling tool.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class ConversationCurrentStudent implements CurrentStudent {

    private final Repository repository;

    /**
     * Creates the adapter.
     *
     * @param repository port used to load the conversation that owns the tool call
     */
    @Inject
    public ConversationCurrentStudent(Repository repository) {
        this.repository = repository;
    }

    @Override
    public String phone() {
        return user().map(User::getPhoneNumber).orElse(null);
    }

    @Override
    public String email() {
        return user().map(User::getEmail).orElse(null);
    }

    private Optional<User> user() {
        String chatId = ConversationContext.current();
        if (chatId == null) {
            return Optional.empty();
        }
        return repository.findConversationById(chatId).map(Chat::getUser);
    }
}
