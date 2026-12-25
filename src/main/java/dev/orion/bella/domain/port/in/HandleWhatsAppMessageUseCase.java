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
package dev.orion.bella.domain.port.in;

/**
 * Driving port for an incoming WhatsApp text or voice note.
 *
 * @author Rodrigo Prestes Machado
 */
public interface HandleWhatsAppMessageUseCase {

    /**
     * Answers a text message and sends the reply back on WhatsApp.
     *
     * @param from          sender phone number
     * @param text          message body
     * @param phoneNumberId business phone number id from the webhook
     * @param messageId     WhatsApp message id
     */
    void handleText(String from, String text, String phoneNumberId, String messageId);

    /**
     * Downloads, transcribes and answers a voice note.
     *
     * @param from          sender phone number
     * @param mediaId       WhatsApp media id
     * @param mimeType      audio MIME type
     * @param phoneNumberId business phone number id from the webhook
     * @param messageId     WhatsApp message id
     */
    void handleAudio(String from, String mediaId, String mimeType, String phoneNumberId, String messageId);
}
