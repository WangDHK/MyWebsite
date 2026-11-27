package com.jasper.platform.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Loads repo-root / backend {@code .env} into the Spring Environment early,
 * so {@code PURCHASE_OCR_API_KEY} works for local {@code mvn spring-boot:run}
 * and IDE launches (Docker Compose already injects env from {@code .env}).
 */
public class DotEnvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path envFile = locateEnvFile();
        if (envFile == null) {
            return;
        }
        Map<String, Object> values = parseEnvFile(envFile);
        if (values.isEmpty()) {
            return;
        }
        environment.getPropertySources().addFirst(new MapPropertySource("dotenvFile", values));
    }

    private static Path locateEnvFile() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path[] candidates = new Path[] {
                cwd.resolve(".env"),
                cwd.resolve("../.env").normalize(),
                cwd.resolve("../../.env").normalize(),
                cwd.resolve("backend/demo/.env").normalize(),
        };
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }

    private static Map<String, Object> parseEnvFile(Path file) {
        Map<String, Object> map = new LinkedHashMap<>();
        List<String> lines;
        try {
            lines = readAllLinesFlexible(file);
        } catch (IOException ignored) {
            return map;
        }
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if ((value.startsWith("\"") && value.endsWith("\""))
                    || (value.startsWith("'") && value.endsWith("'"))) {
                value = value.substring(1, value.length() - 1);
            }
            // Prefer .env for OCR keys so a stale/wrong DASHSCOPE_API_KEY in the
            // OS environment cannot silently break recognition.
            boolean ocrKey = "PURCHASE_OCR_API_KEY".equals(key) || "DASHSCOPE_API_KEY".equals(key);
            if (!ocrKey) {
                if (System.getenv(key) != null && !System.getenv(key).isBlank()) {
                    continue;
                }
                if (System.getProperty(key) != null && !System.getProperty(key).isBlank()) {
                    continue;
                }
            }
            if (value.isBlank()) {
                continue;
            }
            map.put(key, value);
        }
        return map;
    }

    private static List<String> readAllLinesFlexible(Path file) throws IOException {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException utf8Fail) {
            // PowerShell Set-Content on Windows may write UTF-16 LE.
            return Files.readAllLines(file, StandardCharsets.UTF_16LE);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
