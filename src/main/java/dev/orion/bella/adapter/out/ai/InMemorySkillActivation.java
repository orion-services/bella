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

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import dev.orion.bella.domain.port.out.SkillActivation;

/**
 * In-memory {@link SkillActivation} used by unit tests.
 *
 * <p>A mark records both the current turn and that the skill stays in context
 * for later replies of the same conversation, matching a skill that remains in
 * chat memory after {@code activate_skill}.</p>
 *
 * @author Rodrigo Prestes Machado
 */
public class InMemorySkillActivation implements SkillActivation {

    private final ConcurrentMap<String, Boolean> activated = new ConcurrentHashMap<>();

    private final Set<String> inContext = ConcurrentHashMap.newKeySet();

    /**
     * {@inheritDoc}
     */
    @Override
    public void mark(String conversationId) {
        if (conversationId != null) {
            activated.put(conversationId, Boolean.TRUE);
            inContext.add(conversationId);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean consume(String conversationId) {
        return activated.remove(conversationId) != null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean remainsInContext(String conversationId) {
        return conversationId != null && inContext.contains(conversationId);
    }
}
