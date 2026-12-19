package com.firdauscollective.backend.services;

import com.firdauscollective.backend.dtos.checkout.CreateRazorpayOrderRequest;
import com.firdauscollective.backend.dtos.checkout.RazorpayOrderResponse;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class RazorpayService {

    private final String BASE_URL = "https://api.razorpay.com/v1";
    private final String ORDER_ENDPOINT = "/orders";

    @Getter
    private final String keyId;
    private final String keySecret;

    private final RestClient client;

    public RazorpayService(@Value("${razorpay.key-id:}") String keyId, @Value("${razorpay.key-secret:}") String keySecret, RestClient.Builder builder) {
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.client = builder
                .baseUrl(this.BASE_URL)
                .defaultHeader("Authorization", "Basic " + this.encodeIdSecret())
                .defaultHeader("Accept", "application/json")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    public RazorpayOrderResponse createOrder(CreateRazorpayOrderRequest payload) {
        return this.client.post().uri(this.ORDER_ENDPOINT).body(payload).retrieve().body(RazorpayOrderResponse.class);
    }

    public boolean verifyRazorpayPayment(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature)
            throws InvalidKeyException, NoSuchAlgorithmException {
        String payload = razorpayOrderId + "|" + razorpayPaymentId;

        Mac sha256Hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256Hmac.init(secretKey);

        String signature = HexFormat.of().formatHex(sha256Hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        return MessageDigest.isEqual(
                signature.getBytes(StandardCharsets.UTF_8),
                razorpaySignature.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String encodeIdSecret() {
        String auth = this.keyId + ":" + this.keySecret;
        return Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
    }
}
