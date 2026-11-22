package com.Hospital.api.integration.llm;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.StatusCodeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@EnableConfigurationProperties(LlmProperties.class)
public class LlmClient {
    /** Only the current user message carries an image. */
    public record Message(String role, String content, Image image) {
        public Message(String role, String content) {
            this(role, content, null);
        }
    }

    /** Base64 image without the data-URL prefix. Images cannot be sanitized, so they are never logged. */
    public record Image(String mimeType, String data) {
        @Override
        public String toString() {
            return "Image[mimeType=" + mimeType + ", data=<" + (data == null ? 0 : data.length()) + " chars>]";
        }
    }

    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent";
    private static final String CLAUDE_URL = "https://api.anthropic.com/v1/messages";
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final Pattern ERROR_MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final int MAX_DETAIL = 200;

    private final String provider;
    private final String model;
    private final String apiKey;
    private final RestClient restClient;

    @Autowired
    public LlmClient(LlmProperties properties) {
        this(properties, RestClient.builder().requestFactory(timeoutFactory()));
    }

    LlmClient(LlmProperties properties, RestClient.Builder builder) {
        this.provider = properties.provider() == null || properties.provider().isBlank()
                ? "gemini" : properties.provider().trim().toLowerCase();
        this.apiKey = properties.apiKey();
        String defaultModel = defaultModel(provider);
        this.model = properties.model() == null || properties.model().isBlank()
                ? defaultModel : properties.model().trim();
        this.restClient = builder.build();
        log.info("Assistant LLM provider={} model={} configured={}", provider, model, isConfigured());
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Sends the prompt to the configured provider. Every text is passed through {@link PromptSanitizer} first,
     * with {@code knownNames} masked as well; the caller's strings are not changed.
     */
    public String complete(String systemPrompt, List<Message> messages, Collection<String> knownNames) {
        if (!isConfigured()) {
            throw new StatusCodeException("Trợ lý chưa được cấu hình", 503);
        }
        // Image input is wired only for Gemini and Claude; the Groq default model is text-only.
        if ("groq".equals(provider) && messages.stream().anyMatch(m -> m.image() != null)) {
            throw new BadRequestException("Nhà cung cấp hiện tại không hỗ trợ ảnh");
        }
        String safePrompt = PromptSanitizer.sanitize(systemPrompt, knownNames);
        List<Message> safeMessages = messages.stream()
                .map(m -> new Message(m.role(), PromptSanitizer.sanitize(m.content(), knownNames), m.image()))
                .toList();
        String answer;
        try {
            answer = switch (provider) {
                case "claude" -> callClaude(safePrompt, safeMessages);
                case "groq" -> callGroq(safePrompt, safeMessages);
                default -> callGemini(safePrompt, safeMessages);
            };
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            logFailure(status, category(status),
                    PromptSanitizer.sanitize(errorDetail(e.getResponseBodyAsString()), knownNames));
            throw status == 429 || status == 503 ? busy() : unavailable();
        } catch (ResourceAccessException e) {
            boolean timeout = e.getCause() instanceof SocketTimeoutException;
            logFailure(null, timeout ? "TIMEOUT" : "NETWORK", e.getCause() == null ? "" : e.getCause().getClass().getSimpleName());
            throw timeout ? busy() : unavailable();
        } catch (RuntimeException e) {
            logFailure(null, "UNEXPECTED", e.getClass().getSimpleName());
            throw unavailable();
        }
        if (answer == null || answer.isBlank()) {
            logFailure(null, "EMPTY_ANSWER", "");
            throw unavailable();
        }
        return answer;
    }

    // Logs only provider, model, status, category and a short provider error message: never the key, headers,
    // prompt, history or the raw response body.
    private void logFailure(Integer status, String category, String detail) {
        log.warn("LLM call failed: provider={} model={} status={} category={} detail={}",
                provider, model, status == null ? "-" : status, category, detail);
    }

    private static String category(int status) {
        return switch (status) {
            case 400 -> "BAD_REQUEST";
            case 401, 403 -> "AUTH";
            case 404 -> "INVALID_MODEL";
            case 429 -> "RATE_LIMIT";
            case 503 -> "OVERLOADED";
            default -> status >= 500 ? "SERVER" : "CLIENT";
        };
    }

    private static String errorDetail(String body) {
        Matcher m = ERROR_MESSAGE.matcher(body == null ? "" : body);
        if (!m.find()) {
            return "";
        }
        String detail = m.group(1);
        return detail.length() > MAX_DETAIL ? detail.substring(0, MAX_DETAIL) + "…" : detail;
    }

    private static String defaultModel(String provider) {
        return switch (provider) {
            case "gemini" -> "gemini-3.5-flash-lite";
            case "claude" -> "claude-sonnet-5-5";
            case "groq" -> "llama-3.3-70b-versatile";
            default -> throw new IllegalStateException("Unsupported assistant.llm.provider: " + provider);
        };
    }

    private static SimpleClientHttpRequestFactory timeoutFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(60));
        return factory;
    }

    private static StatusCodeException unavailable() {
        return new StatusCodeException("Không kết nối được dịch vụ trợ lý", 502);
    }

    private static StatusCodeException busy() {
        return new StatusCodeException("Trợ lý đang quá tải, vui lòng thử lại sau", 503);
    }

    private String callGemini(String systemPrompt, List<Message> messages) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (Message m : messages) {
            List<Map<String, Object>> parts = new ArrayList<>();
            if (m.image() != null) {
                parts.add(Map.of("inline_data", Map.of("mime_type", m.image().mimeType(), "data", m.image().data())));
            }
            parts.add(Map.of("text", m.content()));
            contents.add(Map.of(
                    "role", "assistant".equals(m.role()) ? "model" : "user",
                    "parts", parts));
        }
        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", contents);
        Map<?, ?> response = post(GEMINI_URL, body, "x-goog-api-key", apiKey, model);
        List<?> candidates = list(response, "candidates");
        if (candidates.isEmpty()) {
            return null;
        }
        Map<?, ?> content = map(candidates.get(0), "content");
        return joinText(list(content, "parts"));
    }

    private String callClaude(String systemPrompt, List<Message> messages) {
        List<Map<String, Object>> msgs = new ArrayList<>();
        for (Message m : messages) {
            Object content = m.image() == null ? m.content() : List.of(
                    Map.of("type", "image", "source", Map.of("type", "base64",
                            "media_type", m.image().mimeType(), "data", m.image().data())),
                    Map.of("type", "text", "text", m.content()));
            msgs.add(Map.of("role", m.role(), "content", content));
        }
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", 1024,
                "system", systemPrompt,
                "messages", msgs);
        Map<?, ?> response = restClient.post().uri(CLAUDE_URL)
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve().body(Map.class);
        return joinText(list(response, "content"));
    }

    private String callGroq(String systemPrompt, List<Message> messages) {
        List<Map<String, Object>> msgs = new ArrayList<>();
        msgs.add(Map.of("role", "system", "content", systemPrompt));
        for (Message m : messages) {
            msgs.add(Map.of("role", m.role(), "content", m.content()));
        }
        Map<String, Object> body = Map.of("model", model, "messages", msgs);
        Map<?, ?> response = post(GROQ_URL, body, "Authorization", "Bearer " + apiKey);
        List<?> choices = list(response, "choices");
        if (choices.isEmpty()) {
            return null;
        }
        Object content = map(choices.get(0), "message").get("content");
        return content == null ? null : content.toString();
    }

    private Map<?, ?> post(String url, Map<String, Object> body, String headerName, String headerValue,
                           Object... uriVars) {
        return restClient.post().uri(url, uriVars)
                .header(headerName, headerValue)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve().body(Map.class);
    }

    private static String joinText(List<?> blocks) {
        StringBuilder sb = new StringBuilder();
        for (Object block : blocks) {
            if (block instanceof Map<?, ?> b && b.get("text") != null
                    && (!b.containsKey("type") || "text".equals(b.get("type")))) {
                sb.append(b.get("text"));
            }
        }
        return sb.toString();
    }

    private static List<?> list(Map<?, ?> source, String key) {
        return source != null && source.get(key) instanceof List<?> l ? l : List.of();
    }

    private static Map<?, ?> map(Object source, String key) {
        return source instanceof Map<?, ?> m && m.get(key) instanceof Map<?, ?> r ? r : Map.of();
    }
}
