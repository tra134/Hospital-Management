package com.Hospital.api.modules.payment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * VNPay sandbox settings. Values come from properties; the defaults are dummies.
 * Real values are entered by the owner in Phase 5.
 */
@Component
public class VNPayConfig {
    public static String vnp_PayUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    public static String vnp_TmnCode = "DUMMY_TMN_CODE";
    public static String secretKey = "dummy-vnpay-secret";

    private static final SecureRandom RANDOM = new SecureRandom();

    public VNPayConfig(
            @Value("${payment.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String payUrl,
            @Value("${payment.vnpay.tmn-code:DUMMY_TMN_CODE}") String tmnCode,
            @Value("${payment.vnpay.secret-key:dummy-vnpay-secret}") String secret
    ) {
        vnp_PayUrl = payUrl;
        vnp_TmnCode = tmnCode;
        secretKey = secret;
    }

    public static String hashAllFields(Map<String, String> fields) {
        List<String> names = new ArrayList<>(fields.keySet());
        Collections.sort(names);
        StringBuilder sb = new StringBuilder();
        for (String name : names) {
            String value = fields.get(name);
            if (value != null && !value.isEmpty()) {
                if (sb.length() > 0) sb.append('&');
                sb.append(name).append('=').append(value);
            }
        }
        return hmacSHA512(secretKey, sb.toString());
    }

    public static String hmacSHA512(final String key, final String data) {
        try {
            if (key == null || data == null) {
                throw new NullPointerException();
            }
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            hmac512.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            return "";
        }
    }

    public static String getRandomNumber(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
