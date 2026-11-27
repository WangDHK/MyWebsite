package com.jasper.platform.service.tools;

import com.jasper.platform.config.ToolsUploadProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stages public tool uploads under a dedicated directory and supports TTL purge.
 * Prefer deleting immediately after use; the scheduler is a safety net.
 */
@Component
public class EphemeralUploadStore {

    private static final Logger log = LoggerFactory.getLogger(EphemeralUploadStore.class);

    private final ToolsUploadProperties properties;

    public EphemeralUploadStore(ToolsUploadProperties properties) {
        this.properties = properties;
    }

    public Path root() {
        return Path.of(properties.getDir() == null ? "./data/tools-uploads" : properties.getDir())
                .toAbsolutePath()
                .normalize();
    }

    public Path stage(MultipartFile file) throws IOException {
        Path dir = root();
        Files.createDirectories(dir);
        String original = file.getOriginalFilename() == null ? "upload.bin" : file.getOriginalFilename();
        String safe = sanitizeFileName(original);
        String name = Instant.now().toEpochMilli() + "_" + UUID.randomUUID().toString().substring(0, 8) + "_" + safe;
        Path target = dir.resolve(name);
        file.transferTo(target);
        return target;
    }

    /** Stage bytes under a job subdirectory (kept until job completes / TTL purge). */
    public Path stageBytes(String jobId, int index, String originalName, byte[] bytes) throws IOException {
        Path dir = root().resolve("jobs").resolve(sanitizeToken(jobId));
        Files.createDirectories(dir);
        String safe = sanitizeFileName(originalName == null ? "upload.bin" : originalName);
        Path target = dir.resolve(index + "_" + safe);
        Files.write(target, bytes);
        return target;
    }

    public void deleteJobDir(String jobId) {
        Path dir = root().resolve("jobs").resolve(sanitizeToken(jobId));
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(this::deleteQuietly);
        } catch (Exception ex) {
            log.warn("Failed to delete job dir {}: {}", dir, ex.toString());
        }
    }

    private static String sanitizeFileName(String original) {
        String safe = original.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fff]", "_");
        if (safe.length() > 80) {
            safe = safe.substring(safe.length() - 80);
        }
        return safe.isBlank() ? "upload.bin" : safe;
    }

    private static String sanitizeToken(String token) {
        String safe = token == null ? "unknown" : token.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        return safe.isBlank() ? "unknown" : safe;
    }

    public void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (Exception ex) {
            log.warn("Failed to delete ephemeral upload {}: {}", path, ex.toString());
        }
    }

    /**
     * Deletes files under the upload root whose last-modified time is older than retention.
     *
     * @return number of deleted files
     */
    public int purgeExpired() {
        Duration retention = Duration.ofHours(Math.max(1, properties.getRetentionHours()));
        Instant cutoff = Instant.now().minus(retention);
        Path dir = root();
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        int deleted = 0;
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path path : (Iterable<Path>) stream::iterator) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }
                try {
                    FileTime modified = Files.getLastModifiedTime(path);
                    if (modified.toInstant().isBefore(cutoff)) {
                        Files.deleteIfExists(path);
                        deleted++;
                    }
                } catch (Exception ex) {
                    log.warn("Purge skipped for {}: {}", path, ex.toString());
                }
            }
        } catch (IOException ex) {
            log.warn("Cannot list ephemeral upload dir {}: {}", dir, ex.toString());
        }
        if (deleted > 0) {
            log.info(
                    "Purged {} ephemeral tool upload(s) older than {}h from {}",
                    deleted,
                    retention.toHours(),
                    dir);
        }
        return deleted;
    }
}
