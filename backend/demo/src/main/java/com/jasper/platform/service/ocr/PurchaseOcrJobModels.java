package com.jasper.platform.service.ocr;

import com.jasper.platform.dto.PurchaseOcrDtos.ProductDto;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

final class PurchaseOcrJobModels {

    private PurchaseOcrJobModels() {
    }

    enum JobStatus {
        queued,
        running,
        completed,
        failed
    }

    enum ImageStatus {
        queued,
        running,
        done,
        failed
    }

    static final class ImageTask {
        final String imageId;
        final int index;
        final String fileName;
        final String contentType;
        volatile Path storedPath;
        volatile ImageStatus status = ImageStatus.queued;
        volatile String errorMessage;
        volatile String rawText;
        final List<String> warnings = new CopyOnWriteArrayList<>();
        final List<ProductDto> products = new CopyOnWriteArrayList<>();

        ImageTask(String imageId, int index, String fileName, String contentType, Path storedPath) {
            this.imageId = imageId;
            this.index = index;
            this.fileName = fileName;
            this.contentType = contentType;
            this.storedPath = storedPath;
        }
    }

    static final class Job {
        final String jobId;
        final long createdAtEpochMs;
        volatile long updatedAtEpochMs;
        volatile JobStatus status = JobStatus.queued;
        volatile int currentIndex;
        final List<ImageTask> images = new ArrayList<>();

        Job(String jobId, long createdAtEpochMs) {
            this.jobId = jobId;
            this.createdAtEpochMs = createdAtEpochMs;
            this.updatedAtEpochMs = createdAtEpochMs;
        }
    }
}
