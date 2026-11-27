package com.jasper.platform.service.tools;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EphemeralUploadCleanupJob {

    private final EphemeralUploadStore ephemeralUploadStore;

    public EphemeralUploadCleanupJob(EphemeralUploadStore ephemeralUploadStore) {
        this.ephemeralUploadStore = ephemeralUploadStore;
    }

    /** Hourly safety net for leftover tool uploads (default retention 24h). */
    @Scheduled(cron = "0 25 * * * *")
    public void purgeExpiredUploads() {
        ephemeralUploadStore.purgeExpired();
    }
}
