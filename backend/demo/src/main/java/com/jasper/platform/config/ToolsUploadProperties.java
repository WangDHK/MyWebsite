package com.jasper.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.tools-upload")
public class ToolsUploadProperties {

    /**
     * Directory for ephemeral tool uploads (OCR multipart staging).
     * Relative paths resolve against the process working directory.
     */
    private String dir = "./data/tools-uploads";

    /** How long leftover files may remain before scheduled purge. */
    private long retentionHours = 24;

    public String getDir() {
        return dir;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }

    public long getRetentionHours() {
        return retentionHours;
    }

    public void setRetentionHours(long retentionHours) {
        this.retentionHours = retentionHours;
    }
}
