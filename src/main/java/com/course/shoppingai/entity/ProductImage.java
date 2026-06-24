package com.course.shoppingai.entity;

import java.time.LocalDateTime;

public class ProductImage {
    private Long imageId;
    private Integer productId;
    private String fileName;
    private String filePath;
    private Integer isCover;
    private Integer sortOrder;
    private LocalDateTime createdAt;

    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }
    public Integer getProductId() { return productId; }
    public void setProductId(Integer productId) { this.productId = productId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public Integer getIsCover() { return isCover; }
    public void setIsCover(Integer isCover) { this.isCover = isCover; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
