package com.Hospital.api.integration.llm;

import com.Hospital.api.common.exception.StatusCodeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(OutputCaptureExtension.class)
class LlmClientTest {
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent";

    private static final List<LlmClient.Message> MESSAGES = List.of(
            new LlmClient.Message("user", "Xin chào"),
            new LlmClient.Message("assistant", "Chào bạn"),
            new LlmClient.Message("user", "Đặt lịch khám"));

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private LlmClient client(String provider, String model, String key) {
        return new LlmClient(new LlmProperties(provider, model, key), builder);
    }

    @Test
    void geminiConfiguredModelOverridesDefault() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent"))
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ok\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("ok", client("gemini", " gemini-3.1-flash-lite ", "k").complete("sys", MESSAGES, List.of()));
        server.verify();
    }

    @Test
    void geminiCallsEndpointAndJoinsParts() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "k"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"model\"")))
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Xin \"},{\"text\":\"chào\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("Xin chào", client("gemini", "", "k").complete("sys", MESSAGES, List.of()));
        server.verify();
    }

    @Test
    void claudeCallsEndpointAndJoinsTextBlocks() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "k"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("claude-sonnet-5-5")))
                .andRespond(withSuccess("{\"content\":[{\"type\":\"text\",\"text\":\"A\"},{\"type\":\"other\",\"text\":\"X\"},{\"type\":\"text\",\"text\":\"B\"}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("AB", client("claude", "", "k").complete("sys", MESSAGES, List.of()));
        server.verify();
    }

    @Test
    void groqCallsEndpointWithBearerAndSystemMessageFirst() {
        server.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer k"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("llama-3.3-70b-versatile")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"role\":\"system\"")))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"Trả lời\"}}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("Trả lời", client("groq", "", "k").complete("sys", MESSAGES, List.of()));
        server.verify();
    }

    @Test
    void notConfiguredThrows503() {
        LlmClient client = client("gemini", "", " ");

        assertFalse(client.isConfigured());
        StatusCodeException e = assertThrows(StatusCodeException.class, () -> client.complete("sys", MESSAGES, List.of()));
        assertEquals(503, e.getStatusCode());
    }

    @Test
    void serverErrorThrows502WithoutKey() {
        server.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        StatusCodeException e = assertThrows(StatusCodeException.class,
                () -> client("groq", "", "secret-key").complete("sys", MESSAGES, List.of()));
        assertEquals(502, e.getStatusCode());
        assertFalse(e.getMessage().contains("secret-key"));
    }

    @Test
    void emptyAnswerThrows502() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(withSuccess("{\"content\":[]}", MediaType.APPLICATION_JSON));

        StatusCodeException e = assertThrows(StatusCodeException.class,
                () -> client("claude", "", "k").complete("sys", MESSAGES, List.of()));
        assertEquals(502, e.getStatusCode());
    }

    @ParameterizedTest
    @CsvSource({
            "429, 503, RATE_LIMIT",
            "503, 503, OVERLOADED",
            "404, 502, INVALID_MODEL",
            "401, 502, AUTH",
            "403, 502, AUTH",
            "400, 502, BAD_REQUEST",
            "500, 502, SERVER"
    })
    void providerErrorsMapToStatusAndAreLoggedWithoutSecrets(int providerStatus, int expectedStatus, String category,
                                                            CapturedOutput output) {
        server.expect(requestTo(GEMINI_URL))
                .andRespond(withStatus(HttpStatus.valueOf(providerStatus)).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":" + providerStatus + ",\"message\":\"Provider said no\"}}"));

        StatusCodeException e = assertThrows(StatusCodeException.class,
                () -> client("gemini", "", "secret-key").complete("system secret prompt",
                        List.of(new LlmClient.Message("user", "history secret text")), List.of()));

        assertEquals(expectedStatus, e.getStatusCode());
        assertFalse(e.getMessage().contains("Provider said no"));
        assertTrue(output.getOut().contains("provider=gemini model=gemini-3.5-flash-lite status=" + providerStatus
                + " category=" + category + " detail=Provider said no"));
        assertFalse(output.getAll().contains("secret-key"));
        assertFalse(output.getAll().contains("system secret prompt"));
        assertFalse(output.getAll().contains("history secret text"));
    }

    @Test
    void outgoingPayloadHasNoPlantedPersonalData() {
        List<String> planted = List.of("Nguyễn Văn Phúc", "0901234567", "+84 912 345 678", "phuc.test@example.com",
                "079123456789", "BNA1B2C3D4", "0b1c2d3e4f5a");
        server.expect(requestTo(GEMINI_URL))
                .andExpect(request -> {
                    String body = ((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsString();
                    planted.forEach(value -> assertFalse(body.contains(value), "payload contains " + value));
                    assertTrue(body.contains("viêm họng cấp"));
                    assertTrue(body.contains("Paracetamol"));
                    assertTrue(body.contains("2026-11-24"));
                })
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ok\"}]}}]}",
                        MediaType.APPLICATION_JSON));
        List<LlmClient.Message> messages = List.of(
                new LlmClient.Message("user", "Tôi là nguyễn văn phúc, email phuc.test@example.com"),
                new LlmClient.Message("assistant", "Mã bệnh nhân của bạn là BNA1B2C3D4"),
                new LlmClient.Message("user", "Gọi tôi số +84 912 345 678, mã đặt lịch 0b1c2d3e4f5a"));
        String prompt = "Triệu chứng: viêm họng cấp, liên hệ 0901234567, CCCD 079123456789; Paracetamol; tái khám 2026-11-24";

        assertEquals("ok", client("gemini", "", "k").complete(prompt, messages, List.of("Nguyễn Văn Phúc")));
        server.verify();
        assertTrue(messages.get(0).content().contains("nguyễn văn phúc"), "caller's messages must not change");
    }

    @Test
    void timeoutThrows503AndIsLogged(CapturedOutput output) {
        server.expect(requestTo(GEMINI_URL)).andRespond(withException(new SocketTimeoutException("Read timed out")));

        StatusCodeException e = assertThrows(StatusCodeException.class,
                () -> client("gemini", "", "secret-key").complete("sys", MESSAGES, List.of()));

        assertEquals(503, e.getStatusCode());
        assertTrue(output.getOut().contains("status=- category=TIMEOUT"));
        assertFalse(output.getAll().contains("secret-key"));
    }

    @Test
    void providerErrorDetailIsSanitizedInLog(CapturedOutput output) {
        server.expect(requestTo(GEMINI_URL))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"Bad text near Nguyễn Văn Phúc 0901234567\"}}"));

        assertThrows(StatusCodeException.class,
                () -> client("gemini", "", "k").complete("sys", MESSAGES, List.of("Nguyễn Văn Phúc")));

        assertTrue(output.getOut().contains("detail=Bad text near [TÊN] [SĐT]"));
        assertFalse(output.getAll().contains("0901234567"));
        assertFalse(output.getAll().contains("Nguyễn Văn Phúc"));
    }

    @Test
    void longProviderMessageIsCutInLog(CapturedOutput output) {
        server.expect(requestTo(GEMINI_URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"" + "x".repeat(300) + "\"}}"));

        assertThrows(StatusCodeException.class, () -> client("gemini", "", "k").complete("sys", MESSAGES, List.of()));

        assertTrue(output.getOut().contains("detail=" + "x".repeat(200) + "…"));
        assertFalse(output.getOut().contains("x".repeat(201)));
    }

    @Test
    void unknownProviderFailsAtStartup() {
        assertThrows(IllegalStateException.class, () -> client("openai", "", "k"));
        assertTrue(client("gemini", "", "k").isConfigured());
    }

    private static final List<LlmClient.Message> IMAGE_MESSAGES = List.of(
            new LlmClient.Message("user", "Xin chào"),
            new LlmClient.Message("user", "Ảnh gì?", new LlmClient.Image("image/png", "aGVsbG8=")));

    @Test
    void geminiSendsImageAsInlineData(CapturedOutput output) {
        server.expect(requestTo(GEMINI_URL))
                .andExpect(request -> {
                    String body = ((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsString();
                    assertTrue(body.contains("\"inline_data\":{"), body);
                    assertTrue(body.contains("\"mime_type\":\"image/png\""), body);
                    assertTrue(body.contains("\"data\":\"aGVsbG8=\""), body);
                    assertEquals(1, body.split("inline_data", -1).length - 1, "image only on current message");
                })
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ok\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("ok", client("gemini", "", "k").complete("sys", IMAGE_MESSAGES, List.of()));
        server.verify();
        assertFalse(output.getAll().contains("aGVsbG8="));
    }

    @Test
    void claudeSendsImageAsBase64Block() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(request -> {
                    String body = ((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsString();
                    assertTrue(body.contains("\"type\":\"image\""), body);
                    assertTrue(body.contains("\"source\":{"), body);
                    assertTrue(body.contains("\"media_type\":\"image/png\""), body);
                    assertTrue(body.contains("\"data\":\"aGVsbG8=\""), body);
                    assertTrue(body.contains("\"content\":\"Xin chào\""), "history stays plain text: " + body);
                })
                .andRespond(withSuccess("{\"content\":[{\"type\":\"text\",\"text\":\"ok\"}]}",
                        MediaType.APPLICATION_JSON));

        assertEquals("ok", client("claude", "", "k").complete("sys", IMAGE_MESSAGES, List.of()));
        server.verify();
    }

    @Test
    void groqRejectsImageWith400WithoutCallingProvider() {
        StatusCodeException e = assertThrows(StatusCodeException.class,
                () -> client("groq", "", "k").complete("sys", IMAGE_MESSAGES, List.of()));

        assertEquals(400, e.getStatusCode());
        assertEquals("Nhà cung cấp hiện tại không hỗ trợ ảnh", e.getMessage());
        server.verify();
    }

    @Test
    void startupLogShowsProviderAndConfiguredButNoKey(CapturedOutput output) {
        client("claude", "", "secret-key");

        assertTrue(output.getOut().contains("Assistant LLM provider=claude model=claude-sonnet-5-5 configured=true"));
        assertFalse(output.getAll().contains("secret-key"));
    }
}
