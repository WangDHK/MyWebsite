package com.jasper.platform.service;

import com.jasper.platform.config.PurchaseOcrProperties;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrResponseDto;
import com.jasper.platform.service.ocr.DashScopeMultimodalClient;
import com.jasper.platform.service.ocr.PurchaseOcrJsonValidator;
import com.jasper.platform.service.tools.EphemeralUploadStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PurchaseOrderOcrService {

    private static final String USER_PROMPT = """
            你是中药饮片进货单 OCR 助手。请识别图片中的全部商品行，只输出一个 JSON 对象（不要 Markdown，不要解释）。

            硬性规则：
            1. 只提取图中能看清的信息；看不清的字段填 null，对应商品 status 设为 "uncertain"。
            2. 不要猜测、补全、改写名称/批号/数字。
            3. productName 只填品名短名（如「党参」「黄芪」），严禁夹带下列票面噪音：
               - 包装规格（如 1kg/袋、2.25kg/袋、500g/袋）
               - 品类后缀（如 中药饮片、饮片）
               - 其它说明文字
               错误示例：「党参 1kg/袋 中药饮片」；正确示例：「党参」。包装信息只能写在 packages，不能写进 productName。
            4. 完整性优先：图中每一条可见商品行都必须输出；禁止因批号不清、字段不全或与上一条相似而跳过整行。
            5. 不要合并、去重或删除商品；即使名称批号相同也要按出现顺序各输出一条。
            6. packages 必须列出该商品的每一种包装规格及其袋数，保留原始顺序；禁止只取第一种，禁止合并规格，禁止漏掉任一条包装行。
            7. productCode 字段填写「物料批号 / 批号」，不是「物料编号 / 货号 / 品号」：
               - 票面常同时出现「物料编号」和「物料批号」；微信文本需要的是批号，必须把批号写入 productCode。
               - 严禁把物料编号填进 productCode。若只看到编号、看不到批号，productCode 填 null，status 设为 "uncertain"，但商品行本身仍必须保留。
               - 批号常见形式为「字母 + 数字」，例如 j26100236（小写 j 开头）。
               - 严禁把字母 j/J 认成数字 1，把 l/I 认成 1，把 O 认成 0。
               - 若批号看起来像 126100236，但票面首字符更像 j，必须输出 j26100236，不要输出 126100236。
               - 若首字符实在分不清是 j 还是 1，productCode 填你更确信的写法，并将 status 设为 uncertain。
            8. JSON 格式必须严格如下：
            {
              "products": [
                {
                  "productName": "党参",
                  "productCode": "j26100236",
                  "totalWeight": 21,
                  "weightUnit": "kg",
                  "status": "success",
                  "packages": [
                    { "weight": 2.25, "unit": "kg", "quantity": 1 },
                    { "weight": 3, "unit": "kg", "quantity": 2 }
                  ]
                }
              ],
              "warnings": []
            }
            说明：示例里 productCode 的值 j26100236 是物料批号。
            status 只能是 success / uncertain / failed。
            """;

    private static final String RETRY_PROMPT_SUFFIX = """

            【补全复查】上一次抽取可能遗漏了部分商品行或包装规格。请重新仔细通读整张单据，
            按从上到下、从左到右再次完整输出全部可见商品；packages 也必须完整，不要省略。
            仍然只输出一个 JSON 对象。
            """;

    private final PurchaseOcrProperties properties;
    private final DashScopeMultimodalClient dashScopeClient;
    private final PurchaseOcrJsonValidator jsonValidator;
    private final EphemeralUploadStore ephemeralUploadStore;

    public PurchaseOrderOcrService(
            PurchaseOcrProperties properties,
            DashScopeMultimodalClient dashScopeClient,
            PurchaseOcrJsonValidator jsonValidator,
            EphemeralUploadStore ephemeralUploadStore) {
        this.properties = properties;
        this.dashScopeClient = dashScopeClient;
        this.jsonValidator = jsonValidator;
        this.ephemeralUploadStore = ephemeralUploadStore;
    }

    public OcrResponseDto recognize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请上传图片文件");
        }
        String contentType = resolveImageContentType(file);
        if (contentType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅支持图片文件（JPG/PNG/WebP/GIF）");
        }

        Path staged = null;
        try {
            staged = ephemeralUploadStore.stage(file);
            byte[] bytes = Files.readAllBytes(staged);
            return recognizeBytes(bytes, contentType);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "OCR 识别失败: " + truncate(ex.getMessage(), 200));
        } finally {
            ephemeralUploadStore.deleteQuietly(staged);
        }
    }

    /** Core OCR used by sync endpoint and async jobs. Does not manage file lifecycle. */
    public OcrResponseDto recognizeBytes(byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "图片文件为空");
        }
        String apiKey = resolveApiKey();
        if (apiKey.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "未配置 PURCHASE_OCR_API_KEY 或 DASHSCOPE_API_KEY，无法识别");
        }
        String ct = contentType == null || contentType.isBlank() ? "image/jpeg" : contentType;
        String provider = properties.getProvider() == null ? "dashscope" : properties.getProvider().trim();
        if (!"dashscope".equalsIgnoreCase(provider)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "当前仅实现 dashscope provider，请将 app.purchase-ocr.provider 设为 dashscope");
        }

        try {
            String dataUrl = "data:" + ct + ";base64," + Base64.getEncoder().encodeToString(bytes);
            String text = dashScopeClient.chatWithImage(apiKey, dataUrl, USER_PROMPT);
            OcrResponseDto first = jsonValidator.parseAndValidate(text);

            try {
                String retryText =
                        dashScopeClient.chatWithImage(apiKey, dataUrl, USER_PROMPT + RETRY_PROMPT_SUFFIX);
                OcrResponseDto second = jsonValidator.parseAndValidate(retryText);
                OcrResponseDto richer = preferRicher(first, second);
                if (richness(second) > richness(first)) {
                    richer.getWarnings().add("补全复查比首次更完整，已采用复查结果");
                } else if (looksSparse(first) && richness(second) == richness(first)) {
                    richer.getWarnings().add("两次识别结果偏少，请人工核对是否有遗漏");
                }
                return richer;
            } catch (Exception ignored) {
                return first;
            }
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "OCR 识别失败: " + truncate(ex.getMessage(), 200));
        }
    }

    public String resolveImageContentTypePublic(MultipartFile file) {
        return resolveImageContentType(file);
    }

    /** Empty products, or any product with weight but no package lines. */
    private static boolean looksSparse(OcrResponseDto dto) {
        if (dto == null || dto.getProducts() == null || dto.getProducts().isEmpty()) {
            return true;
        }
        return dto.getProducts().stream()
                .anyMatch(
                        p ->
                                p.getTotalWeight() != null
                                        && (p.getPackages() == null || p.getPackages().isEmpty()));
    }

    private static OcrResponseDto preferRicher(OcrResponseDto a, OcrResponseDto b) {
        return richness(b) > richness(a) ? b : a;
    }

    private static int richness(OcrResponseDto dto) {
        if (dto == null || dto.getProducts() == null) {
            return 0;
        }
        int score = dto.getProducts().size() * 100;
        for (var p : dto.getProducts()) {
            if (p.getProductName() != null && !p.getProductName().isBlank()) {
                score += 5;
            }
            if (p.getProductCode() != null && !p.getProductCode().isBlank()) {
                score += 5;
            }
            if (p.getTotalWeight() != null) {
                score += 5;
            }
            if (p.getPackages() != null) {
                score += p.getPackages().size() * 10;
            }
        }
        return score;
    }

    private String resolveApiKey() {
        String configured = properties.getApiKey() == null ? "" : properties.getApiKey().trim();
        if (!configured.isEmpty()) {
            return configured;
        }
        String fromPurchaseEnv = System.getenv("PURCHASE_OCR_API_KEY");
        if (fromPurchaseEnv != null && !fromPurchaseEnv.isBlank()) {
            return fromPurchaseEnv.trim();
        }
        // Last resort: read project .env directly (IDE launches often miss dotenv loading).
        String fromFile = readKeyFromDotEnv("PURCHASE_OCR_API_KEY");
        if (fromFile != null && !fromFile.isBlank()) {
            return fromFile.trim();
        }
        return "";
    }

    private static String readKeyFromDotEnv(String key) {
        java.nio.file.Path cwd = java.nio.file.Path.of("").toAbsolutePath().normalize();
        java.nio.file.Path[] candidates = new java.nio.file.Path[] {
                cwd.resolve(".env"),
                cwd.resolve("../.env").normalize(),
                cwd.resolve("../../.env").normalize(),
        };
        for (java.nio.file.Path file : candidates) {
            if (!java.nio.file.Files.isRegularFile(file)) {
                continue;
            }
            try (java.util.stream.Stream<String> lines =
                    java.nio.file.Files.lines(file, java.nio.charset.StandardCharsets.UTF_8)) {
                for (String line : (Iterable<String>) lines::iterator) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("#") || !trimmed.startsWith(key + "=")) {
                        continue;
                    }
                    String value = trimmed.substring(key.length() + 1).trim();
                    if ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    if (!value.isBlank()) {
                        return value;
                    }
                }
            } catch (Exception ignored) {
                // try next candidate
            }
        }
        return "";
    }

    private static String resolveImageContentType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null && contentType.toLowerCase().startsWith("image/")) {
            return contentType.toLowerCase();
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        if (name.endsWith(".gif")) {
            return "image/gif";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return null;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
