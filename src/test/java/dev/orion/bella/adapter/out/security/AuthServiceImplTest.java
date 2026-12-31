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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import dev.orion.bella.domain.model.User;

/**
 * JWT claim checks for {@link AuthServiceImpl}. Signature verification stays
 * with SmallRye JWT; these tests only cover payload decoding.
 *
 * @author Rodrigo Prestes Machado
 */
class AuthServiceImplTest {

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(JsonMapper.builder().build());
    }

    @Test
    void resolveUser_acceptsConfirmedEmail() {
        User user = authService.resolveUser(token(
                "{\"c_hash\":\"abc\",\"email\":\"ana@example.com\",\"emailValid\":true}"));

        assertEquals("abc", user.getOrionUserHash());
        assertEquals("ana@example.com", user.getEmail());
    }

    @Test
    void resolveUser_rejectsUnconfirmedEmail() {
        assertThrows(IllegalArgumentException.class, () -> authService.resolveUser(token(
                "{\"c_hash\":\"abc\",\"email\":\"ana@example.com\",\"emailValid\":false}")));
    }

    @Test
    void resolveUser_rejectsMissingEmailValidClaim() {
        assertThrows(IllegalArgumentException.class, () -> authService.resolveUser(token(
                "{\"c_hash\":\"abc\",\"email\":\"ana@example.com\"}")));
    }

    /**
     * Builds an unsigned JWT-shaped token. {@link AuthServiceImpl} only decodes
     * the payload segment.
     *
     * @param payload JSON claims
     * @return a three-part token
     */
    private static String token(String payload) {
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String body = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return header + "." + body + ".sig";
    }
}
