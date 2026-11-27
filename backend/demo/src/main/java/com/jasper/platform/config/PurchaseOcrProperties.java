package com.jasper.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.purchase-ocr")
public class PurchaseOcrProperties {

    /**
     * DashScope / Model Studio API key.
     * Prefer env PURCHASE_OCR_API_KEY or DASHSCOPE_API_KEY.
     */
    private String apiKey = "";

    /**
     * DashScope HTTP API root, e.g.
     * https://cn-beijing.maas.qianwenaiapi.com/api/v1
     */
    private String baseUrl = "https://cn-beijing.maas.qianwenaiapi.com/api/v1";

    /**
     * Multimodal model id, e.g. qwen3.8-flash
     */
    private String model = "qwen3.8-flash";

    /**
     * Provider id for future swapping (dashscope | openai-compatible).
     */
    private String provider = "dashscope";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }
}
