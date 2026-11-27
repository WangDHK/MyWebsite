package com.jasper.platform.service.ocr;

import com.jasper.platform.dto.PurchaseOcrDtos.OcrResponseDto;
import com.jasper.platform.dto.PurchaseOcrDtos.PackageLineDto;
import com.jasper.platform.dto.PurchaseOcrDtos.ProductDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Validates model JSON before it enters formal product records.
 */
@Component
public class PurchaseOcrJsonValidator {

    private static final Set<String> ALLOWED_STATUS =
            Set.of("success", "uncertain", "failed", "confirmed");

    private final ObjectMapper objectMapper;

    public PurchaseOcrJsonValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public OcrResponseDto parseAndValidate(String jsonText) {
        if (jsonText == null || jsonText.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OCR 返回空内容，已拒绝入库");
        }
        String json = extractJsonObject(jsonText.trim());
        final JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "OCR 返回不是合法 JSON，已拒绝入库");
        }
        if (!root.isObject() || !root.path("products").isArray()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "OCR JSON 缺少 products 数组，已拒绝入库");
        }

        OcrResponseDto dto = new OcrResponseDto();
        dto.setRawText(json);
        List<ProductDto> products = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        JsonNode warningsNode = root.path("warnings");
        if (warningsNode.isArray()) {
            for (JsonNode w : warningsNode) {
                if (w.isTextual() && !w.asText().isBlank()) {
                    warnings.add(w.asText());
                }
            }
        }

        int index = 0;
        for (JsonNode node : root.path("products")) {
            index++;
            if (!node.isObject()) {
                warnings.add("第 " + index + " 条商品不是对象，已跳过");
                continue;
            }
            try {
                ProductDto product = objectMapper.treeToValue(node, ProductDto.class);
                normalizeProduct(product, warnings, index);
                products.add(product);
            } catch (Exception ex) {
                warnings.add("第 " + index + " 条商品解析失败，已跳过");
            }
        }

        dto.setProducts(products);
        if (products.isEmpty()) {
            warnings.add("校验后没有任何可用商品记录");
        }
        dto.setWarnings(warnings);
        return dto;
    }

    private static void normalizeProduct(ProductDto product, List<String> warnings, int index) {
        if (product.getPackages() == null) {
            product.setPackages(new ArrayList<>());
        }
        if (product.getWeightUnit() == null || product.getWeightUnit().isBlank()) {
            product.setWeightUnit("kg");
        }

        String rawName = product.getProductName() == null ? "" : product.getProductName().trim();
        String cleanedName = sanitizeProductName(rawName);
        if (!cleanedName.equals(rawName) && !rawName.isEmpty()) {
            warnings.add(
                    "第 "
                            + index
                            + " 条品名已去掉包装/品类噪音：「"
                            + rawName
                            + "」→「"
                            + cleanedName
                            + "」");
        }
        product.setProductName(cleanedName.isEmpty() ? null : cleanedName);

        String status = product.getStatus() == null ? "" : product.getStatus().trim().toLowerCase(Locale.ROOT);
        if (!status.isEmpty() && !ALLOWED_STATUS.contains(status)) {
            warnings.add("第 " + index + " 条 status 非法，已改为 uncertain");
            status = "uncertain";
        }

        // Heuristic: all-digit batch codes starting with 1 are often misread "j" + digits (e.g. j26100236 → 126100236).
        // Do NOT auto-correct; mark uncertain and warn for human confirmation.
        String code = product.getProductCode() == null ? "" : product.getProductCode().trim();
        if (code.matches("^1\\d{6,}$")) {
            status = "uncertain";
            warnings.add(
                    "第 "
                            + index
                            + " 条批号「"
                            + code
                            + "」疑似把字母 j 误识为 1，请人工核对（常见应为 j"
                            + code.substring(1)
                            + "）");
            product.setProductCode(code);
        }

        boolean missingCore =
                isBlank(product.getProductName())
                        || isBlank(product.getProductCode())
                        || product.getTotalWeight() == null;
        if (status.isEmpty()) {
            status = missingCore ? "uncertain" : "success";
        } else if ("success".equals(status) && missingCore) {
            status = "uncertain";
            warnings.add("第 " + index + " 条核心字段不完整，status 改为 uncertain");
        }
        product.setStatus(status);

        List<PackageLineDto> cleaned = new ArrayList<>();
        for (PackageLineDto pkg : product.getPackages()) {
            if (pkg == null) {
                continue;
            }
            if (pkg.getUnit() == null || pkg.getUnit().isBlank()) {
                pkg.setUnit(product.getWeightUnit());
            }
            cleaned.add(pkg);
        }
        product.setPackages(cleaned);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Strip ticket noise commonly glued onto herb names by OCR, e.g.
     * "党参 1kg/袋 中药饮片" → "党参".
     */
    static String sanitizeProductName(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        String s = name.trim();
        // Packaging specs: 1kg/袋、2.25 kg / 袋、500g/袋装 …
        s = s.replaceAll("(?i)\\d+(?:\\.\\d+)?\\s*(?:kg|g)\\s*/\\s*袋(?:装)?", " ");
        // Category suffixes / labels
        s = s.replace("中药饮片", " ");
        s = s.replaceAll("饮片", " ");
        // Collapse leftover punctuation/spaces
        s = s.replaceAll("[，,、/|]+", " ");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    private static String extractJsonObject(String content) {
        if (content.startsWith("```")) {
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start >= 0 && end > start) {
                return content.substring(start, end + 1);
            }
        }
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return content.substring(start, end + 1);
        }
        return content;
    }
}
