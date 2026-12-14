package com.Hospital.api.modules.payment.client;

import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.payment.config.MomoConfig;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The HTTP layer is replaced by an interceptor, so MoMo is never contacted. */
class MomoClientTest {

    private MomoConfig config;
    private final List<String> urls = new ArrayList<>();
    private final List<String> bodies = new ArrayList<>();
    private int status;
    private String responseBody;
    private IOException failure;

    @BeforeEach
    void setUp() {
        config = new MomoConfig();
        config.setPartnerCode("PARTNER");
        config.setAccessKey("access");
        config.setSecretKey("secret");
        urls.clear();
        bodies.clear();
        status = 200;
        failure = null;
    }

    private MomoClient client() {
        Interceptor fake = chain -> {
            Request request = chain.request();
            urls.add(request.url().toString());
            Buffer buffer = new Buffer();
            request.body().writeTo(buffer);
            bodies.add(buffer.readUtf8());
            if (failure != null) {
                throw failure;
            }
            return new Response.Builder()
                    .request(request).protocol(Protocol.HTTP_1_1).code(status).message("m")
                    .body(ResponseBody.create(responseBody, MediaType.parse("application/json")))
                    .build();
        };
        return new MomoClient(config, new OkHttpClient.Builder().addInterceptor(fake).build());
    }

    @Test
    @DisplayName("A successful create call returns the pay link and deep link from MoMo")
    void create_success() {
        responseBody = "{\"resultCode\":0,\"payUrl\":\"https://pay\",\"deeplink\":\"momo://x\"}";

        MomoClient.CreateResult result = client().create("o1", "r1", "61000", "http://r", "http://ipn", 15);

        assertThat(result.payUrl()).isEqualTo("https://pay");
        assertThat(result.deeplink()).isEqualTo("momo://x");
        assertThat(urls).containsExactly("https://test-payment.momo.vn/v2/gateway/api/create");
        assertThat(bodies.get(0)).contains("\"orderId\":\"o1\"").contains("\"signature\":\"");
    }

    @Test
    @DisplayName("MoMo refusing the payment gives a specific message, not a generic server error")
    void create_businessError() {
        responseBody = "{\"resultCode\":1003,\"message\":\"Transaction was cancelled\"}";

        assertThatThrownBy(() -> client().create("o1", "r1", "61000", "http://r", "http://ipn", 15))
                .isInstanceOf(StatusCodeException.class)
                .hasMessageContaining("Transaction was cancelled").hasMessageContaining("1003")
                .satisfies(e -> assertThat(((StatusCodeException) e).getStatusCode()).isEqualTo(502));
    }

    @Test
    @DisplayName("A network failure says that MoMo cannot be reached")
    void create_networkError() {
        failure = new IOException("timeout");

        assertThatThrownBy(() -> client().create("o1", "r1", "61000", "http://r", "http://ipn", 15))
                .isInstanceOf(StatusCodeException.class)
                .hasMessageContaining("Cannot reach MoMo").hasMessageContaining("timeout");
    }

    @Test
    @DisplayName("An HTTP error page from MoMo says that MoMo is not available, with the status")
    void create_httpError() {
        status = 503;
        responseBody = "<html>down</html>";

        assertThatThrownBy(() -> client().create("o1", "r1", "61000", "http://r", "http://ipn", 15))
                .isInstanceOf(StatusCodeException.class)
                .hasMessageContaining("503");
    }

    @Test
    @DisplayName("Mock mode fakes the create call and never uses the network")
    void create_mock() {
        config.setMock(true);
        failure = new IOException("must not be called");

        MomoClient.CreateResult result = client().create("o1", "r1", "61000", "http://r", "http://ipn", 15);

        assertThat(result.payUrl()).contains("o1");
        assertThat(result.deeplink()).contains("o1");
        assertThat(urls).isEmpty();
    }

    @Test
    @DisplayName("A refund posts the signed request to the refund endpoint and reports success")
    void refund_success() {
        responseBody = "{\"resultCode\":0,\"message\":\"Success\",\"transId\":777}";

        MomoClient.RefundResult result = client().refund("RF1", "RF1", "61000", 999L, "late");

        assertThat(result.success()).isTrue();
        assertThat(result.refundTransId()).isEqualTo("777");
        assertThat(urls).containsExactly("https://test-payment.momo.vn/v2/gateway/api/refund");
        assertThat(bodies.get(0)).contains("\"transId\":999").contains("\"amount\":61000")
                .contains("\"orderId\":\"RF1\"").contains("\"signature\":\"");
    }

    @Test
    @DisplayName("A refund the MoMo side refuses is reported with its code and message")
    void refund_refused() {
        responseBody = "{\"resultCode\":1080,\"message\":\"Refund window closed\"}";

        MomoClient.RefundResult result = client().refund("RF1", "RF1", "61000", 999L, "late");

        assertThat(result.success()).isFalse();
        assertThat(result.resultCode()).isEqualTo(1080);
        assertThat(result.message()).isEqualTo("Refund window closed");
    }

    @Test
    @DisplayName("Mock mode fakes the refund call too")
    void refund_mock() {
        config.setMock(true);
        failure = new IOException("must not be called");

        assertThat(client().refund("RF1", "RF1", "61000", 999L, "late").success()).isTrue();
        assertThat(urls).isEmpty();
    }
}
