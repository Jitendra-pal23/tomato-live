
package com.tomato.tomato_live.payment.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class HmacSignatureService {

    private static final long TOLERANCE_SECONDS = 300;

    public boolean verifySignature(
            String payload,
            String signatureHeader,
            String secret) {

        try {
            String timestamp = null;
            String receivedSignature = null;

            for (String part : signatureHeader.split(",")) {
                String[] keyValue = part.trim().split("=", 2);

                if (keyValue.length != 2) {
                    return false;
                }

                if (keyValue[0].equals("t")) {
                    timestamp = keyValue[1];
                } else if (keyValue[0].equals("v1")) {
                    receivedSignature = keyValue[1];
                }
            }

            if (timestamp == null || receivedSignature == null) {
                return false;
            }

            long timestampValue = Long.parseLong(timestamp);
            long currentTime = Instant.now().getEpochSecond();

            if (Math.abs(currentTime - timestampValue)
                    > TOLERANCE_SECONDS) {
                return false;
            }

            String signedPayload = timestamp + "." + payload;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] expectedHash = mac.doFinal(
                    signedPayload.getBytes(StandardCharsets.UTF_8)
            );

            byte[] receivedHash =
                    HexFormat.of().parseHex(receivedSignature);

            return MessageDigest.isEqual(
                    expectedHash,
                    receivedHash
            );

        } catch (Exception e) {
            return false;
        }
    }
}
