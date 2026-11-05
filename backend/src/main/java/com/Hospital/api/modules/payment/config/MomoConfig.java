package com.Hospital.api.modules.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.codec.binary.Hex;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "payment.momo")
public class MomoConfig {

    private static final String HMAC_SHA256 = "HmacSHA256";

    // Automatically injected from application.yml
    private String partnerCode;
    private String accessKey;
    private String secretKey;

    public String hashSignature(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_SHA256);

        SecretKeySpec keySpec = new SecretKeySpec(
                secretKey.getBytes(StandardCharsets.UTF_8),
                HMAC_SHA256
        );

        mac.init(keySpec);

        byte[] rawHmac = mac.doFinal(
                data.getBytes(StandardCharsets.UTF_8)
        );

        return Hex.encodeHexString(rawHmac);
    }
}