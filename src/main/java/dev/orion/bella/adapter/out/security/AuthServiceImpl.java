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
package dev.orion.bella.adapter.out.security;

import java.util.Base64;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import dev.orion.bella.domain.model.User;
import dev.orion.bella.domain.port.out.AuthPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Adapter that decodes Orion Users JWT tokens without a full cryptographic re-check
 * (signature/issuer are already verified upstream by SmallRye JWT / {@code JwtAuthFilter}
 * before this class is invoked). Ownership of web conversations is denormalized directly
 * on the chat row (see {@code ChatEntity}), so no separate local users table is needed.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class AuthServiceImpl implements AuthPort {

    /** Jackson mapper used to parse the JWT payload. */
    private final ObjectMapper objectMapper;

    /**
     * Creates the auth service.
     *
     * @param objectMapper Jackson mapper used to parse the JWT payload
     */
    @Inject
    public AuthServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String extractUserHash(String jwtToken) {
        JsonNode claims = decodePayload(jwtToken);
        if (!claims.has("c_hash")) {
            throw new IllegalArgumentException(
                    "Hash not found in JWT token. Available claims: " + claims.propertyNames());
        }
        return claims.get("c_hash").asString();
    }

    @Override
    public String extractEmail(String jwtToken) {
        JsonNode claims = decodePayload(jwtToken);
        if (!claims.has("email")) {
            throw new IllegalArgumentException(
                    "Email not found in JWT token. Available claims: " + claims.propertyNames());
        }
        return claims.get("email").asString();
    }

    @Override
    public User resolveUser(String jwtToken) {
        JsonNode claims = decodePayload(jwtToken);
        User user = new User();
        if (claims.has("c_hash")) {
            user.setOrionUserHash(claims.get("c_hash").asString());
        }
        if (claims.has("email")) {
            user.setEmail(claims.get("email").asString());
        }
        if (user.getOrionUserHash() == null) {
            throw new IllegalArgumentException(
                    "Hash not found in JWT token. Available claims: " + claims.propertyNames());
        }
        requireValidatedEmail(claims);
        return user;
    }

    /**
     * Orion Users 0.0.8 issues a JWT only after the account email is confirmed
     * and includes the {@code emailValid} claim. Tokens without that claim, or
     * with {@code emailValid} other than {@code true}, are rejected.
     *
     * @param claims decoded JWT payload
     */
    private static void requireValidatedEmail(JsonNode claims) {
        JsonNode emailValid = claims.get("emailValid");
        if (emailValid == null || !emailValid.isBoolean() || !emailValid.asBoolean()) {
            throw new IllegalArgumentException("Email is not validated in JWT token");
        }
    }

    /**
     * Decodes the (already-verified) JWT payload segment into a JSON tree.
     *
     * @param jwtToken the raw JWT token
     * @return the decoded claims
     */
    private JsonNode decodePayload(String jwtToken) {
        try {
            String[] parts = jwtToken.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid JWT token format");
            }
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
            return objectMapper.readTree(payload);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to decode JWT token", e);
        }
    }

}
