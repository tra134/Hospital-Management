package com.Hospital.api.modules.payment.client;

import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.payment.config.MomoConfig;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;

/** Calls the MoMo gateway (create and refund). With payment.momo.mock=true nothing is sent. */
@Slf4j
@Component
public class MomoClient {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final String CREATE_PATH = "/v2/gateway/api/create";
    private static final String REFUND_PATH = "/v2/gateway/api/refund";
    private static final String REQUEST_TYPE = "captureWallet";
    private static final String EXTRA_DATA = "ew0KImVtYWlsIjogImh1b25neGRAZ21haWwuY29tIg0KfQ==";
    private static final String ORDER_INFO = "Thanh toan phieu kham benh Hospital Management";

    public record CreateResult(String payUrl, String deeplink) {
    }

    public record RefundResult(boolean success, int resultCode, String message, String refundTransId, String rawPayload) {
    }

    private final MomoConfig config;
    private final OkHttpClient httpClient;

    @Autowired
    public MomoClient(MomoConfig config) {
        this(config, new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(15))
                .build());
    }

    public MomoClient(MomoConfig config, OkHttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
    }

    public boolean isMock() {
        return config.isMock();
    }

    public CreateResult create(String orderId, String requestId, String amount, String redirectUrl,
                               String ipnUrl, long expireMinutes) {
        if (config.isMock()) {
            return new CreateResult("https://mock.momo.local/pay/" + orderId, "momo://mock/" + orderId);
        }
        String signatureRaw = "accessKey=" + config.getAccessKey() + "&amount=" + amount + "&extraData=" + EXTRA_DATA
                + "&ipnUrl=" + ipnUrl + "&orderId=" + orderId + "&orderInfo=" + ORDER_INFO
                + "&partnerCode=" + config.getPartnerCode() + "&redirectUrl=" + redirectUrl
                + "&requestId=" + requestId + "&requestType=" + REQUEST_TYPE;

        JsonObject json = new JsonObject();
        json.addProperty("partnerCode", config.getPartnerCode());
        json.addProperty("partnerName", "Test");
        json.addProperty("storeId", config.getPartnerCode());
        json.addProperty("requestId", requestId);
        json.addProperty("amount", amount);
        json.addProperty("orderId", orderId);
        json.addProperty("orderInfo", ORDER_INFO);
        json.addProperty("redirectUrl", redirectUrl);
        json.addProperty("ipnUrl", ipnUrl);
        json.addProperty("lang", "vi");
        json.addProperty("extraData", EXTRA_DATA);
        json.addProperty("requestType", REQUEST_TYPE);
        json.addProperty("signature", sign(signatureRaw));
        // Not part of the signature; MoMo expects a number of minutes
        json.addProperty("orderExpireTime", expireMinutes);

        JsonObject body = post(CREATE_PATH, json);
        int resultCode = body.has("resultCode") ? body.get("resultCode").getAsInt() : -1;
        if (resultCode != 0) {
            throw new StatusCodeException("MoMo rejected the payment: " + text(body, "message")
                    + " (resultCode " + resultCode + ")", 502);
        }
        return new CreateResult(text(body, "payUrl"), text(body, "deeplink"));
    }

    public RefundResult refund(String orderId, String requestId, String amount, long transId, String description) {
        if (config.isMock()) {
            return new RefundResult(true, 0, "Mock refund", "mock-" + orderId, null);
        }
        String signatureRaw = "accessKey=" + config.getAccessKey() + "&amount=" + amount
                + "&description=" + description + "&orderId=" + orderId
                + "&partnerCode=" + config.getPartnerCode() + "&requestId=" + requestId + "&transId=" + transId;

        JsonObject json = new JsonObject();
        json.addProperty("partnerCode", config.getPartnerCode());
        json.addProperty("orderId", orderId);
        json.addProperty("requestId", requestId);
        json.addProperty("amount", Long.parseLong(amount));
        json.addProperty("transId", transId);
        json.addProperty("lang", "vi");
        json.addProperty("description", description);
        json.addProperty("signature", sign(signatureRaw));

        JsonObject body = post(REFUND_PATH, json);
        int resultCode = body.has("resultCode") ? body.get("resultCode").getAsInt() : -1;
        return new RefundResult(resultCode == 0, resultCode, text(body, "message"),
                text(body, "transId"), body.toString());
    }

    private JsonObject post(String path, JsonObject json) {
        Request request = new Request.Builder()
                .url(config.getEndpoint() + path)
                .post(RequestBody.create(json.toString(), JSON))
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            String raw = response.body() == null ? "" : response.body().string();
            JsonObject body = parse(raw);
            // MoMo answers business errors with HTTP 200 and a resultCode, so a bad status is a gateway problem
            if (!response.isSuccessful() && body == null) {
                throw new StatusCodeException("MoMo is not available (HTTP " + response.code() + ")", 502);
            }
            if (body == null) {
                throw new StatusCodeException("MoMo returned an unreadable response", 502);
            }
            return body;
        } catch (IOException e) {
            log.warn("MoMo call to {} failed: {}", path, e.getMessage());
            throw new StatusCodeException("Cannot reach MoMo: " + e.getMessage(), 502);
        }
    }

    private String sign(String raw) {
        try {
            return config.hashSignature(raw);
        } catch (Exception e) {
            throw new StatusCodeException("Cannot sign the MoMo request", 500);
        }
    }

    private static JsonObject parse(String raw) {
        try {
            return new Gson().fromJson(raw, JsonObject.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String text(JsonObject body, String field) {
        return body.has(field) && !body.get(field).isJsonNull() ? body.get(field).getAsString() : null;
    }
}
