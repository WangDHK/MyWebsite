package com.jasper.platform.dto;

import java.util.ArrayList;
import java.util.List;

public final class PurchaseOcrDtos {

    private PurchaseOcrDtos() {
    }

    public static class PackageLineDto {
        private Double weight;
        private String unit;
        private Integer quantity;

        public Double getWeight() {
            return weight;
        }

        public void setWeight(Double weight) {
            this.weight = weight;
        }

        public String getUnit() {
            return unit;
        }

        public void setUnit(String unit) {
            this.unit = unit;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    public static class ProductDto {
        private String productName;
        private String productCode;
        private Double totalWeight;
        private String weightUnit;
        private String status;
        private List<PackageLineDto> packages = new ArrayList<>();

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public String getProductCode() {
            return productCode;
        }

        public void setProductCode(String productCode) {
            this.productCode = productCode;
        }

        public Double getTotalWeight() {
            return totalWeight;
        }

        public void setTotalWeight(Double totalWeight) {
            this.totalWeight = totalWeight;
        }

        public String getWeightUnit() {
            return weightUnit;
        }

        public void setWeightUnit(String weightUnit) {
            this.weightUnit = weightUnit;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public List<PackageLineDto> getPackages() {
            return packages;
        }

        public void setPackages(List<PackageLineDto> packages) {
            this.packages = packages != null ? packages : new ArrayList<>();
        }
    }

    public static class OcrResponseDto {
        private List<ProductDto> products = new ArrayList<>();
        private String rawText;
        private List<String> warnings = new ArrayList<>();

        public List<ProductDto> getProducts() {
            return products;
        }

        public void setProducts(List<ProductDto> products) {
            this.products = products != null ? products : new ArrayList<>();
        }

        public String getRawText() {
            return rawText;
        }

        public void setRawText(String rawText) {
            this.rawText = rawText;
        }

        public List<String> getWarnings() {
            return warnings;
        }

        public void setWarnings(List<String> warnings) {
            this.warnings = warnings != null ? warnings : new ArrayList<>();
        }
    }

    public static class OcrJobCreateResponse {
        private String jobId;

        public OcrJobCreateResponse() {
        }

        public OcrJobCreateResponse(String jobId) {
            this.jobId = jobId;
        }

        public String getJobId() {
            return jobId;
        }

        public void setJobId(String jobId) {
            this.jobId = jobId;
        }
    }

    public static class OcrJobImageDto {
        private String imageId;
        private int index;
        private String fileName;
        /** queued | running | done | failed */
        private String status;
        private String errorMessage;
        private String rawText;
        private List<String> warnings = new ArrayList<>();
        private List<ProductDto> products = new ArrayList<>();

        public String getImageId() {
            return imageId;
        }

        public void setImageId(String imageId) {
            this.imageId = imageId;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public String getRawText() {
            return rawText;
        }

        public void setRawText(String rawText) {
            this.rawText = rawText;
        }

        public List<String> getWarnings() {
            return warnings;
        }

        public void setWarnings(List<String> warnings) {
            this.warnings = warnings != null ? warnings : new ArrayList<>();
        }

        public List<ProductDto> getProducts() {
            return products;
        }

        public void setProducts(List<ProductDto> products) {
            this.products = products != null ? products : new ArrayList<>();
        }
    }

    public static class OcrJobStatusDto {
        private String jobId;
        /** queued | running | completed | failed */
        private String status;
        private int total;
        private int completed;
        private int failed;
        /** 1-based index currently processing; 0 if idle */
        private int currentIndex;
        private long updatedAtEpochMs;
        private List<OcrJobImageDto> images = new ArrayList<>();

        public String getJobId() {
            return jobId;
        }

        public void setJobId(String jobId) {
            this.jobId = jobId;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public int getTotal() {
            return total;
        }

        public void setTotal(int total) {
            this.total = total;
        }

        public int getCompleted() {
            return completed;
        }

        public void setCompleted(int completed) {
            this.completed = completed;
        }

        public int getFailed() {
            return failed;
        }

        public void setFailed(int failed) {
            this.failed = failed;
        }

        public int getCurrentIndex() {
            return currentIndex;
        }

        public void setCurrentIndex(int currentIndex) {
            this.currentIndex = currentIndex;
        }

        public long getUpdatedAtEpochMs() {
            return updatedAtEpochMs;
        }

        public void setUpdatedAtEpochMs(long updatedAtEpochMs) {
            this.updatedAtEpochMs = updatedAtEpochMs;
        }

        public List<OcrJobImageDto> getImages() {
            return images;
        }

        public void setImages(List<OcrJobImageDto> images) {
            this.images = images != null ? images : new ArrayList<>();
        }
    }
}
