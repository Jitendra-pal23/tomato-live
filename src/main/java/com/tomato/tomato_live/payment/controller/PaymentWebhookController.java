
package com.tomato.tomato_live.payment.controller;

import tools.jackson.databind.ObjectMapper;
import com.tomato.tomato_live.payment.dto.PaymentWebhookRequest;
import com.tomato.tomato_live.payment.service.HmacSignatureService;
import com.tomato.tomato_live.payment.service.PaymentWebhookService;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final HmacSignatureService hmacSignatureService;
    private final PaymentWebhookService paymentWebhookService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @Value("${payment.webhook.secret}")
    private String webhookSecret;

    public PaymentWebhookController(
            HmacSignatureService hmacSignatureService,
            PaymentWebhookService paymentWebhookService,
            ObjectMapper objectMapper,
            Validator validator) {
        this.hmacSignatureService = hmacSignatureService;
        this.paymentWebhookService = paymentWebhookService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Object>> handleWebhook(
            @RequestHeader("X-Signature") String signature,
            @RequestBody String rawPayload) {


        // Verify the original request body before processing it.
        if (!hmacSignatureService.verifySignature(
                rawPayload,
                signature,
                webhookSecret)) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid payment signature"
            );
        }

        try {
            PaymentWebhookRequest request =
                    objectMapper.readValue(
                            rawPayload,
                            PaymentWebhookRequest.class
                    );

            var violations = validator.validate(request);

            if (!violations.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid webhook request data"
                );
            }

            boolean processed =
                    paymentWebhookService.processPaymentEvent(request);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "processed", processed,
                    "message", processed
                            ? "Payment event processed successfully"
                            : "Duplicate event ignored"
            ));

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid webhook payload"
            );
        }
    }
}
