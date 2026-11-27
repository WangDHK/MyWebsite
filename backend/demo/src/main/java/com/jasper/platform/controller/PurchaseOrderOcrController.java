package com.jasper.platform.controller;

import com.jasper.platform.config.PurchaseOcrProperties;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrJobCreateResponse;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrJobStatusDto;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrResponseDto;
import com.jasper.platform.service.PurchaseOrderOcrService;
import com.jasper.platform.service.ocr.PurchaseOcrJobService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/tools/purchase-orders")
public class PurchaseOrderOcrController {

    private final PurchaseOrderOcrService purchaseOrderOcrService;
    private final PurchaseOcrJobService purchaseOcrJobService;
    private final PurchaseOcrProperties purchaseOcrProperties;

    public PurchaseOrderOcrController(
            PurchaseOrderOcrService purchaseOrderOcrService,
            PurchaseOcrJobService purchaseOcrJobService,
            PurchaseOcrProperties purchaseOcrProperties) {
        this.purchaseOrderOcrService = purchaseOrderOcrService;
        this.purchaseOcrJobService = purchaseOcrJobService;
        this.purchaseOcrProperties = purchaseOcrProperties;
    }

    /**
     * Whether OCR upstream is configured. Does not expose the API key.
     * Public (no login) — tools are open for anonymous use.
     */
    @GetMapping("/ocr/status")
    public Map<String, Object> status() {
        String key = purchaseOcrProperties.getApiKey();
        boolean configured = key != null && !key.isBlank();
        return Map.of(
                "configured", configured,
                "provider",
                purchaseOcrProperties.getProvider() == null ? "dashscope" : purchaseOcrProperties.getProvider(),
                "model", purchaseOcrProperties.getModel() == null ? "" : purchaseOcrProperties.getModel(),
                "baseUrlSet",
                purchaseOcrProperties.getBaseUrl() != null && !purchaseOcrProperties.getBaseUrl().isBlank());
    }

    /**
     * Create an async multi-image OCR job. Processing continues on the server after the client disconnects.
     */
    @PostMapping(value = "/ocr/jobs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OcrJobCreateResponse createJob(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(value = "clientImageIds", required = false) List<String> clientImageIds) {
        return purchaseOcrJobService.createJob(files, clientImageIds);
    }

    @GetMapping("/ocr/jobs/{jobId}")
    public OcrJobStatusDto getJob(@PathVariable String jobId) {
        return purchaseOcrJobService.getJob(jobId);
    }

    @DeleteMapping("/ocr/jobs/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJob(@PathVariable String jobId) {
        purchaseOcrJobService.deleteJob(jobId);
    }

    /**
     * Legacy single-image OCR (kept for compatibility). Prefer async /ocr/jobs for batches.
     */
    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OcrResponseDto ocr(@RequestPart("file") MultipartFile file) {
        return purchaseOrderOcrService.recognize(file);
    }
}
