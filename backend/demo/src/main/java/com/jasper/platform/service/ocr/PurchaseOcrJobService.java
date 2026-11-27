package com.jasper.platform.service.ocr;

import com.jasper.platform.config.ToolsUploadProperties;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrJobCreateResponse;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrJobImageDto;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrJobStatusDto;
import com.jasper.platform.dto.PurchaseOcrDtos.OcrResponseDto;
import com.jasper.platform.dto.PurchaseOcrDtos.ProductDto;
import com.jasper.platform.service.PurchaseOrderOcrService;
import com.jasper.platform.service.ocr.PurchaseOcrJobModels.ImageStatus;
import com.jasper.platform.service.ocr.PurchaseOcrJobModels.ImageTask;
import com.jasper.platform.service.ocr.PurchaseOcrJobModels.Job;
import com.jasper.platform.service.ocr.PurchaseOcrJobModels.JobStatus;
import com.jasper.platform.service.tools.EphemeralUploadStore;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PurchaseOcrJobService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseOcrJobService.class);
    private static final int MAX_FILES = 20;

    private final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private final PurchaseOrderOcrService ocrService;
    private final EphemeralUploadStore uploadStore;
    private final ToolsUploadProperties uploadProperties;
    private final Executor purchaseOcrExecutor;

    public PurchaseOcrJobService(
            PurchaseOrderOcrService ocrService,
            EphemeralUploadStore uploadStore,
            ToolsUploadProperties uploadProperties,
            @Qualifier("purchaseOcrExecutor") Executor purchaseOcrExecutor) {
        this.ocrService = ocrService;
        this.uploadStore = uploadStore;
        this.uploadProperties = uploadProperties;
        this.purchaseOcrExecutor = purchaseOcrExecutor;
    }

    public OcrJobCreateResponse createJob(List<MultipartFile> files, List<String> clientImageIds) {
        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请至少上传一张图片");
        }
        if (files.size() > MAX_FILES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "单次最多上传 " + MAX_FILES + " 张图片");
        }
        if (clientImageIds != null
                && !clientImageIds.isEmpty()
                && clientImageIds.size() != files.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "clientImageIds 数量必须与 files 一致");
        }

        String jobId = UUID.randomUUID().toString().replace("-", "");
        long now = System.currentTimeMillis();
        Job job = new Job(jobId, now);

        int index = 0;
        for (int filePos = 0; filePos < files.size(); filePos++) {
            MultipartFile file = files.get(filePos);
            if (file == null || file.isEmpty()) {
                continue;
            }
            String contentType = ocrService.resolveImageContentTypePublic(file);
            if (contentType == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "仅支持图片文件（JPG/PNG/WebP/GIF）：" + file.getOriginalFilename());
            }
            index++;
            try {
                byte[] bytes = file.getBytes();
                var path = uploadStore.stageBytes(
                        jobId, index, file.getOriginalFilename(), bytes);
                // Pair clientImageIds by original multipart index, not by accepted-file count.
                String clientId =
                        clientImageIds != null && filePos < clientImageIds.size()
                                ? clientImageIds.get(filePos)
                                : null;
                String imageId =
                        clientId != null && !clientId.isBlank()
                                ? clientId.trim()
                                : "img-" + index + "-" + UUID.randomUUID().toString().substring(0, 8);
                job.images.add(
                        new ImageTask(
                                imageId,
                                index,
                                file.getOriginalFilename() == null ? ("image-" + index) : file.getOriginalFilename(),
                                contentType,
                                path));
            } catch (Exception ex) {
                uploadStore.deleteJobDir(jobId);
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "保存上传图片失败: " + ex.getMessage());
            }
        }

        if (job.images.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "没有有效的图片文件");
        }

        jobs.put(jobId, job);
        purchaseOcrExecutor.execute(() -> runJob(jobId));
        return new OcrJobCreateResponse(jobId);
    }

    public OcrJobStatusDto getJob(String jobId) {
        Job job = jobs.get(jobId);
        if (job == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在或已过期");
        }
        return toDto(job);
    }

    public void deleteJob(String jobId) {
        Job removed = jobs.remove(jobId);
        uploadStore.deleteJobDir(jobId);
        if (removed == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在或已过期");
        }
    }

    private void runJob(String jobId) {
        Job job = jobs.get(jobId);
        if (job == null) {
            return;
        }
        job.status = JobStatus.running;
        job.updatedAtEpochMs = System.currentTimeMillis();

        for (ImageTask image : job.images) {
            if (!jobs.containsKey(jobId)) {
                return; // deleted
            }
            job.currentIndex = image.index;
            image.status = ImageStatus.running;
            job.updatedAtEpochMs = System.currentTimeMillis();

            try {
                byte[] bytes = Files.readAllBytes(image.storedPath);
                OcrResponseDto result = ocrService.recognizeBytes(bytes, image.contentType);
                image.products.clear();
                if (result.getProducts() != null) {
                    image.products.addAll(result.getProducts());
                }
                image.warnings.clear();
                if (result.getWarnings() != null) {
                    image.warnings.addAll(result.getWarnings());
                }
                image.rawText = result.getRawText();
                if (image.products.isEmpty()) {
                    image.status = ImageStatus.failed;
                    image.errorMessage = "未识别到商品，请人工核对原图";
                } else {
                    image.status = ImageStatus.done;
                }
            } catch (Exception ex) {
                image.status = ImageStatus.failed;
                image.errorMessage = truncate(ex.getMessage(), 240);
                log.warn("OCR job {} image {} failed: {}", jobId, image.index, ex.toString());
            } finally {
                uploadStore.deleteQuietly(image.storedPath);
                image.storedPath = null;
                job.updatedAtEpochMs = System.currentTimeMillis();
            }
        }

        if (!jobs.containsKey(jobId)) {
            return;
        }
        boolean anyDone = job.images.stream().anyMatch(i -> i.status == ImageStatus.done);
        job.status = anyDone ? JobStatus.completed : JobStatus.failed;
        job.currentIndex = 0;
        job.updatedAtEpochMs = System.currentTimeMillis();
        uploadStore.deleteJobDir(jobId);
    }

    private OcrJobStatusDto toDto(Job job) {
        OcrJobStatusDto dto = new OcrJobStatusDto();
        dto.setJobId(job.jobId);
        dto.setStatus(job.status.name());
        dto.setTotal(job.images.size());
        int completed = 0;
        int failed = 0;
        List<OcrJobImageDto> images = new ArrayList<>();
        for (ImageTask image : job.images) {
            if (image.status == ImageStatus.done) {
                completed++;
            } else if (image.status == ImageStatus.failed) {
                failed++;
            }
            OcrJobImageDto img = new OcrJobImageDto();
            img.setImageId(image.imageId);
            img.setIndex(image.index);
            img.setFileName(image.fileName);
            img.setStatus(image.status.name());
            img.setErrorMessage(image.errorMessage);
            img.setRawText(image.rawText);
            img.setWarnings(new ArrayList<>(image.warnings));
            List<ProductDto> products = new ArrayList<>();
            for (ProductDto p : image.products) {
                products.add(p);
            }
            img.setProducts(products);
            images.add(img);
        }
        dto.setCompleted(completed);
        dto.setFailed(failed);
        dto.setCurrentIndex(job.currentIndex);
        dto.setUpdatedAtEpochMs(job.updatedAtEpochMs);
        dto.setImages(images);
        return dto;
    }

    @Scheduled(cron = "0 40 * * * *")
    public void purgeExpiredJobs() {
        long retentionHours = Math.max(1, uploadProperties.getRetentionHours());
        long cutoff = System.currentTimeMillis() - Duration.ofHours(retentionHours).toMillis();
        Iterator<Map.Entry<String, Job>> it = jobs.entrySet().iterator();
        int removed = 0;
        while (it.hasNext()) {
            Map.Entry<String, Job> entry = it.next();
            Job job = entry.getValue();
            if (job.updatedAtEpochMs < cutoff) {
                it.remove();
                uploadStore.deleteJobDir(entry.getKey());
                removed++;
            }
        }
        if (removed > 0) {
            log.info("Purged {} expired purchase-OCR jobs", removed);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "识别失败";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
