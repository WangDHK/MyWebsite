package com.jasper.platform.service.ocr;

import com.jasper.platform.config.PurchaseOcrProperties;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * DashScope MultiModalConversation-compatible HTTP client.
 * Matches the official Java SDK call shape without pulling the SDK
 * (avoids Jackson conflicts on Spring Boot 4).
 */
@Component
public class DashScopeMultimodalClient {

    private final PurchaseOcrProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public DashScopeMultimodalClient(PurchaseOcrProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    /**
     * @param dataUrl image as data:image/...;base64,...
     * @param prompt  user text instruction
     * @return assistant text content
     */
    public String chatWithImage(String apiKey, String dataUrl, String prompt) {
        String base = trimTrailingSlash(properties.getBaseUrl());
        String url = base + "/services/aigc/multimodal-generation/generation";

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("result_format", "message");
        // Low temperature + fixed seed: OCR extraction must be stable across re-runs.
        parameters.put("temperature", 0.1);
        parameters.put("top_p", 0.3);
        parameters.put("seed", 42);

        Map<String, Object> body = Map.of(
                "model", properties.getModel(),
                "input", Map.of(
                        "messages", List.of(
                                Map.of(
                                        "role", "user",
                                        "content", List.of(
                                                Map.of("image", dataUrl),
                                                Map.of("text", prompt)
                                        )
                                )
                        )
                ),
                "parameters", parameters
        );

        String raw;
        try {
            raw = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(body)
                    .retrieve()
                    .onStatus(status -> status.value() >= 400, (req, res) -> {
                        String err = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                        String hint = err;
                        if (err.contains("InvalidApiKey") || err.contains("Invalid API-key")) {
                            hint = "API Key 无效或未生效。请把正确的 Key 写入项目根目录 .env 的 PURCHASE_OCR_API_KEY，"
                                    + "并重启后端；不要只用系统环境里错误的 DASHSCOPE_API_KEY。原始错误: "
                                    + truncate(err, 240);
                        }
                        throw new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "DashScope 调用失败: " + truncate(hint, 500));
                    })
                    .body(String.class);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "DashScope 请求异常: " + truncate(ex.getMessage(), 200));
        }

        return extractText(raw);
    }

    private String extractText(String rawResponse) {
        try {
            JsonNode root = objectMapper.readTree(rawResponse == null ? "{}" : rawResponse);
            // DashScope multimodal: output.choices[0].message.content[0].text
            JsonNode content = root.path("output").path("choices").path(0).path("message").path("content");
            if (content.isArray() && !content.isEmpty()) {
                JsonNode first = content.get(0);
                if (first != null && first.has("text")) {
                    return first.path("text").asText("");
                }
                if (first != null && first.isTextual()) {
                    return first.asText("");
                }
            }
            // Fallback OpenAI-compatible shape
            String openai = root.path("choices").path(0).path("message").path("content").asText(null);
            if (openai != null && !openai.isBlank()) {
                return openai;
            }
            String message = root.path("message").asText(null);
            if (message != null && !message.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "DashScope: " + truncate(message, 300));
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "DashScope 返回中无文本内容");
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "解析 DashScope 响应失败: " + truncate(ex.getMessage(), 200));
        }
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "https://cn-beijing.maas.qianwenaiapi.com/api/v1";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
