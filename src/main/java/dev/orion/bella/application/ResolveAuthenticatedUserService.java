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
package dev.orion.bella.application;

import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.port.in.ResolveAuthenticatedUserUseCase;
import dev.orion.bella.domain.port.out.AuthPort;

/**
 * Resolves the authenticated web user through {@link AuthPort}.
 *
 * @author Rodrigo Prestes Machado
 */
public class ResolveAuthenticatedUserService implements ResolveAuthenticatedUserUseCase {

    private final AuthPort authPort;

    /**
     * Creates the service.
     *
     * @param authPort port that reads the token claims
     */
    public ResolveAuthenticatedUserService(AuthPort authPort) {
        this.authPort = authPort;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User resolve(String jwtToken) {
        return authPort.resolveUser(jwtToken);
    }
}
