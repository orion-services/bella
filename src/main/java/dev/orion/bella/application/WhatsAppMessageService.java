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

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.orion.bella.domain.port.in.ChatUseCase;
import dev.orion.bella.domain.port.in.HandleWhatsAppMessageUseCase;
import dev.orion.bella.domain.port.out.MediaDownloaderPort;
import dev.orion.bella.domain.port.out.MessageSenderPort;
import dev.orion.bella.domain.port.out.SpeechToTextPort;

/**
 * Handles WhatsApp text and voice notes: typing signal, transcription, chat and reply.
 *
 * @author Rodrigo Prestes Machado
 */
public class WhatsAppMessageService implements HandleWhatsAppMessageUseCase {

    private static final Logger LOG = Logger.getLogger(WhatsAppMessageService.class.getName());

    private static final String TRANSCRIPTION_FAILED =
            "Não consegui transcrever o áudio. Tente novamente ou envie uma mensagem de texto.";

    private static final String AUDIO_ERROR =
            "Desculpe, ocorreu um erro ao processar seu áudio. Tente novamente.";

    private static final String CHAT_ERROR = "Desculpe, ocorreu um erro. Tente novamente.";

    private final ChatUseCase chatUseCase;
    private final MessageSenderPort messageSender;
    private final MediaDownloaderPort mediaDownloader;
    private final SpeechToTextPort speechToText;

    /**
     * Creates the service with the chat use case and WhatsApp ports.
     *
     * @param chatUseCase     chat use case
     * @param messageSender   port that sends WhatsApp messages
     * @param mediaDownloader port that downloads media
     * @param speechToText    port that transcribes audio
     */
    public WhatsAppMessageService(ChatUseCase chatUseCase, MessageSenderPort messageSender,
            MediaDownloaderPort mediaDownloader, SpeechToTextPort speechToText) {
        this.chatUseCase = chatUseCase;
        this.messageSender = messageSender;
        this.mediaDownloader = mediaDownloader;
        this.speechToText = speechToText;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void handleText(String from, String text, String phoneNumberId, String messageId) {
        messageSender.sendTypingIndicator(from, messageId, phoneNumberId);
        replyToPrompt(text, from, phoneNumberId, messageId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void handleAudio(String from, String mediaId, String mimeType, String phoneNumberId, String messageId) {
        messageSender.sendTypingIndicator(from, messageId, phoneNumberId);
        try {
            Optional<String> transcribed = mediaDownloader.downloadMedia(mediaId)
                    .flatMap(data -> speechToText.transcribe(data, mimeType));
            if (transcribed.isEmpty()) {
                messageSender.sendReaction(from, messageId, "", phoneNumberId);
                messageSender.sendTextMessage(from, TRANSCRIPTION_FAILED, phoneNumberId);
            } else {
                replyToPrompt(transcribed.get(), from, phoneNumberId, messageId);
            }
        } catch (RuntimeException exception) {
            LOG.log(Level.SEVERE, "Error processing WhatsApp audio from " + from, exception);
            messageSender.sendReaction(from, messageId, "", phoneNumberId);
            messageSender.sendTextMessage(from, AUDIO_ERROR, phoneNumberId);
        }
    }

    private void replyToPrompt(String prompt, String from, String phoneNumberId, String messageId) {
        try {
            String reply = chatUseCase.chatSync(from, prompt);
            messageSender.sendReaction(from, messageId, "", phoneNumberId);
            boolean sent = messageSender.sendTextMessage(from, reply, phoneNumberId);
            if (!sent) {
                LOG.warning("Failed to send WhatsApp reply to " + from
                        + " - check whatsapp.phone-number-id and whatsapp.access-token");
            }
        } catch (RuntimeException exception) {
            LOG.log(Level.SEVERE, "Error generating reply for " + from, exception);
            messageSender.sendReaction(from, messageId, "", phoneNumberId);
            messageSender.sendTextMessage(from, CHAT_ERROR, phoneNumberId);
        }
    }
}
