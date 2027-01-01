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
package dev.orion.bella.adapter.in.rest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import tools.jackson.databind.ObjectMapper;

import dev.orion.bella.domain.port.in.HandleWhatsAppMessageUseCase;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Webhook that receives WhatsApp Cloud API (Meta) messages and forwards them to
 * {@link HandleWhatsAppMessageUseCase}, which replies with the assistant's answer.
 *
 * <p>Public endpoint (no authentication) as required by Meta's webhook contract; the POST
 * variant validates the {@code X-Hub-Signature-256} header to reject forged requests.
 *
 * @see <a href="https://developers.facebook.com/docs/whatsapp/cloud-api/webhooks">WhatsApp Webhooks</a>
 * @author Rodrigo Prestes Machado
 */
@Path("/webhook/whatsapp")
@Produces(MediaType.TEXT_PLAIN)
public class WhatsAppWebhookResource {

    /** Use case that handles each incoming WhatsApp message. */
    private final HandleWhatsAppMessageUseCase handleWhatsAppMessageUseCase;
    /** Jackson mapper used to parse the raw webhook body after signature validation. */
    private final ObjectMapper objectMapper;

    /** Token expected in the {@code hub.verify_token} query parameter during webhook setup. */
    @ConfigProperty(name = "whatsapp.verify-token", defaultValue = "bella-webhook-verify")
    String verifyToken;

    /** Meta App Secret used to validate the {@code X-Hub-Signature-256} header. */
    @ConfigProperty(name = "whatsapp.app-secret")
    Optional<String> appSecret;

    /** When false, the webhook answers 404 and does not process messages. */
    @ConfigProperty(name = "whatsapp.enabled", defaultValue = "false")
    boolean whatsappEnabled;

    /**
     * Constructs the resource with all required ports.
     *
     * @param handleWhatsAppMessageUseCase use case that answers each incoming message
     * @param objectMapper                 Jackson mapper for parsing the webhook payload
     */
    @Inject
    public WhatsAppWebhookResource(HandleWhatsAppMessageUseCase handleWhatsAppMessageUseCase,
            ObjectMapper objectMapper) {
        this.handleWhatsAppMessageUseCase = handleWhatsAppMessageUseCase;
        this.objectMapper = objectMapper;
    }

    /**
     * Webhook verification (GET), required by Meta when configuring the webhook URL.
     *
     * @param mode      expected to be {@code "subscribe"}
     * @param token     value that must match {@code whatsapp.verify-token}
     * @param challenge value echoed back to Meta on success
     * @return {@code 200} with the challenge body, or {@code 403} if verification fails
     */
    @GET
    public Response verifyWebhook(
            @QueryParam("hub.mode") String mode,
            @QueryParam("hub.verify_token") String token,
            @QueryParam("hub.challenge") String challenge) {
        if (!whatsappEnabled || verifyToken == null || verifyToken.isBlank()) {
            return Response.status(404).build();
        }
        if ("subscribe".equals(mode) && verifyToken.equals(token) && challenge != null) {
            return Response.ok(challenge).build();
        }
        return Response.status(403).build();
    }

    /**
     * Receives WhatsApp messages (POST). Validates the request signature, then processes
     * the message asynchronously and returns {@code 200} immediately to avoid a Meta timeout.
     *
     * @param rawBody   raw JSON body, needed (before deserialization) to validate the HMAC signature
     * @param signature value of the {@code X-Hub-Signature-256} header
     * @return {@code 200} on success/ignored payloads, {@code 403} on an invalid signature
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response receiveWebhook(String rawBody, @HeaderParam("X-Hub-Signature-256") String signature) {
        if (!whatsappEnabled) {
            return Response.status(404).build();
        }
        if (!isValidSignature(rawBody, signature)) {
            Log.warn("Invalid signature on WhatsApp webhook");
            return Response.status(403).build();
        }

        WhatsAppWebhookPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, WhatsAppWebhookPayload.class);
        } catch (Exception e) {
            Log.error("Invalid payload on WhatsApp webhook", e);
            return Response.ok().build();
        }

        if (payload == null || payload.entry == null) {
            return Response.ok().build();
        }

        for (WhatsAppWebhookPayload.WebhookEntry entry : payload.entry) {
            if (entry.changes == null) {
                continue;
            }
            for (WhatsAppWebhookPayload.WebhookChange change : entry.changes) {
                if (change.value == null || change.value.messages == null) {
                    continue;
                }
                String phoneNumberId = change.value.metadata != null ? change.value.metadata.phoneNumberId : null;

                for (WhatsAppWebhookPayload.WebhookMessage msg : change.value.messages) {
                    handleMessage(msg, change.value.contacts, phoneNumberId);
                }
            }
        }

        return Response.ok().build();
    }

    /**
     * Dispatches a single incoming message to the text or audio handling path.
     *
     * @param msg           incoming message
     * @param contacts      contact profiles from the same change event (for the sender's display name)
     * @param phoneNumberId business phone number ID from the webhook metadata
     */
    private void handleMessage(WhatsAppWebhookPayload.WebhookMessage msg,
            List<WhatsAppWebhookPayload.WebhookContact> contacts, String phoneNumberId) {
        String from = msg.from;
        String messageId = msg.id;

        if ("text".equals(msg.type) && msg.text != null && msg.text.body != null && !msg.text.body.isBlank()) {
            Log.info("WhatsApp message from " + from + ": " + msg.text.body);
            dispatch(() -> handleWhatsAppMessageUseCase.handleText(
                    from, msg.text.body.trim(), phoneNumberId, messageId));
        } else if ("audio".equals(msg.type) && msg.audio != null && msg.audio.id != null) {
            Log.info("WhatsApp audio from " + from + " (media id: " + msg.audio.id + ")");
            dispatch(() -> handleWhatsAppMessageUseCase.handleAudio(
                    from, msg.audio.id, msg.audio.mimeType, phoneNumberId, messageId));
        }
    }

    /**
     * Runs the use case off the event loop so the webhook can return immediately.
     *
     * @param work the handling to run
     */
    private void dispatch(Runnable work) {
        Uni.createFrom().item(() -> {
            work.run();
            return Boolean.TRUE;
        })
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
                .subscribe().with(
                        ignored -> {
                        },
                        failure -> Log.error("Error handling WhatsApp message", failure));
    }

    /**
     * Validates the {@code X-Hub-Signature-256} header against the raw request body using
     * HMAC-SHA256 and {@code whatsapp.app-secret}. If no app secret is configured, the request
     * is allowed through with a warning (same "optional feature" pattern already used for
     * {@code whatsapp.access-token}).
     *
     * @param rawBody   raw JSON body as received
     * @param signature value of the {@code X-Hub-Signature-256} header (format {@code sha256=<hex>})
     * @return {@code true} if the signature is valid, or if validation is disabled
     */
    private boolean isValidSignature(String rawBody, String signature) {
        String secret = appSecret.orElse("");
        if (secret.isBlank()) {
            Log.warn("whatsapp.app-secret not configured - webhook rejected");
            return false;
        }
        if (signature == null || !signature.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal((rawBody == null ? "" : rawBody).getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(hash);
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.error("Error validating WhatsApp webhook signature", e);
            return false;
        }
    }
}
