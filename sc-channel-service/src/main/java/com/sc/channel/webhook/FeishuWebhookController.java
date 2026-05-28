package com.sc.channel.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.channel.config.FeishuConfig;
import com.sc.channel.dto.FeishuEvent;
import com.sc.channel.service.DeduplicationService;
import com.sc.channel.service.EventProcessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

/**
 * Feishu webhook endpoint controller.
 * Handles event subscription callbacks, URL verification, and signature verification.
 */
@Slf4j
@RestController
@RequestMapping("/api/channel/feishu")
public class FeishuWebhookController {

    private static final int DEDUP_EXPIRE_SECONDS = 300;
    private static final String SIGNATURE_HEADER = "X-Lark-Signature";
    private static final String TIMESTAMP_HEADER = "X-Lark-Request-Timestamp";
    private static final String NONCE_HEADER = "X-Lark-Request-Nonce";

    private final FeishuConfig feishuConfig;
    private final EventProcessor eventProcessor;
    private final DeduplicationService deduplicationService;
    private final ObjectMapper objectMapper;

    public FeishuWebhookController(FeishuConfig feishuConfig,
                                   EventProcessor eventProcessor,
                                   DeduplicationService deduplicationService,
                                   ObjectMapper objectMapper) {
        this.feishuConfig = feishuConfig;
        this.eventProcessor = eventProcessor;
        this.deduplicationService = deduplicationService;
        this.objectMapper = objectMapper;
    }

    /**
     * Main webhook endpoint for Feishu events.
     * Handles URL verification challenge and all event callbacks.
     *
     * @param requestBody raw request body
     * @param signature   X-Lark-Signature header value
     * @param timestamp   X-Lark-Request-Timestamp header value
     * @param nonce       X-Lark-Request-Nonce header value
     * @return challenge response for URL verification, or empty success for events
     */
    @PostMapping("/webhook")
    public Map<String, Object> handleWebhook(
            @RequestBody String requestBody,
            @RequestHeader(value = SIGNATURE_HEADER, required = false) String signature,
            @RequestHeader(value = TIMESTAMP_HEADER, required = false) String timestamp,
            @RequestHeader(value = NONCE_HEADER, required = false) String nonce) {

        log.debug("Received Feishu webhook event");

        try {
            // Step 1: URL Verification Challenge
            JsonNode requestJson = objectMapper.readTree(requestBody);
            if (requestJson.has("challenge")) {
                log.info("URL verification challenge received");
                String challenge = requestJson.path("challenge").asText();
                return Map.of("challenge", challenge);
            }

            // Step 2: Signature Verification (if signature is provided)
            if (signature != null && !signature.isEmpty()) {
                if (!verifySignature(requestBody, timestamp, nonce, signature)) {
                    log.warn("Signature verification failed, rejecting event");
                    return Map.of("code", 403, "msg", "Signature verification failed");
                }
                log.debug("Signature verification passed");
            }

            // Step 3: Decrypt encrypted event body if encrypt key is configured
            String decryptedBody = requestBody;
            if (requestJson.has("encrypt") && feishuConfig.getEncryptKey() != null) {
                decryptedBody = decryptEventBody(requestJson.path("encrypt").asText());
                requestJson = objectMapper.readTree(decryptedBody);
            }

            // Step 4: Deserialize to FeishuEvent
            FeishuEvent event = objectMapper.treeToValue(requestJson, FeishuEvent.class);

            // Step 5: Deduplication by event_id
            String eventId = event.getHeader() != null ? event.getHeader().getEventId() : null;
            if (eventId != null && deduplicationService.isDuplicate(eventId, DEDUP_EXPIRE_SECONDS)) {
                log.info("Duplicate event {} detected, skipping", eventId);
                return Map.of("code", 0, "msg", "ok");
            }

            // Step 6: Async event processing
            eventProcessor.processEvent(event);

            // Return success immediately (Feishu requires quick response)
            return Map.of("code", 0, "msg", "ok");

        } catch (Exception e) {
            log.error("Error processing Feishu webhook event", e);
            return Map.of("code", 500, "msg", "Internal server error");
        }
    }

    /**
     * Verify the Feishu webhook signature using SHA-256.
     * Signature = SHA256(timestamp + nonce + encrypt_key + body)
     *
     * @param body      the raw request body
     * @param timestamp the timestamp from request headers
     * @param nonce     the nonce from request headers
     * @param signature the expected signature
     * @return true if signature is valid
     */
    private boolean verifySignature(String body, String timestamp, String nonce, String signature) {
        try {
            // Feishu signature algorithm:
            // content = timestamp + nonce + encrypt_key + body
            // signature = sha256(content)
            String content = (timestamp != null ? timestamp : "")
                    + (nonce != null ? nonce : "")
                    + (feishuConfig.getEncryptKey() != null ? feishuConfig.getEncryptKey() : "")
                    + body;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            String calculatedSignature = hexString.toString();
            return calculatedSignature.equals(signature);
        } catch (Exception e) {
            log.error("Error verifying webhook signature", e);
            return false;
        }
    }

    /**
     * Decrypt the encrypted event body using AES-256-GCM.
     * Feishu encrypts the event body when encrypt_key is configured.
     *
     * @param encryptedBase64 the Base64-encoded encrypted data
     * @return the decrypted JSON string
     */
    private String decryptEventBody(String encryptedBase64) {
        try {
            byte[] decoded = Base64.getDecoder().decode(encryptedBase64);

            // First 16 bytes are the IV (initialization vector)
            byte[] iv = new byte[16];
            System.arraycopy(decoded, 0, iv, 0, 16);

            // Remaining bytes are the ciphertext
            byte[] ciphertext = new byte[decoded.length - 16];
            System.arraycopy(decoded, 16, ciphertext, 0, ciphertext.length);

            // Use SHA-256 of the encrypt key as the AES key
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(feishuConfig.getEncryptKey().getBytes(StandardCharsets.UTF_8));
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);

            byte[] decryptedBytes = cipher.doFinal(ciphertext);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Error decrypting event body", e);
            throw new RuntimeException("Failed to decrypt Feishu event body", e);
        }
    }
}
