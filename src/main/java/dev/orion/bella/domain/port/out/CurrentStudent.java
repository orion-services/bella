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
package dev.orion.bella.domain.port.out;

/**
 * Driven port for the student whose conversation is running the current scheduling use case.
 *
 * <p>WhatsApp conversations expose a phone. Web conversations may expose the e-mail from the
 * authenticated account. Outside a conversation both are absent.
 *
 * @author Rodrigo Prestes Machado
 */
public interface CurrentStudent {

    /**
     * @return the phone number of the open conversation, or {@code null} when there is none
     */
    String phone();

    /**
     * @return the e-mail of the open conversation, or {@code null} when there is none
     */
    String email();

    /**
     * @return a student with neither phone nor e-mail
     */
    static CurrentStudent none() {
        return of(null, null);
    }

    /**
     * @param phone conversation phone, or {@code null}
     * @param email conversation e-mail, or {@code null}
     * @return a fixed student identity
     */
    static CurrentStudent of(String phone, String email) {
        return new CurrentStudent() {
            @Override
            public String phone() {
                return phone;
            }

            @Override
            public String email() {
                return email;
            }
        };
    }
}
