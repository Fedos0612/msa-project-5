package com.example.batchprocessing;

public class ProductData {

    private Long productId;
    private Long productSku;
    private String productName;
    private Long productAmount;
    private String productData;
    private String loyalityData;

    public ProductData() {
    }

    public ProductData(
            Long productId,
            Long productSku,
            String productName,
            Long productAmount,
            String productData,
            String loyalityData
    ) {
        this.productId = productId;
        this.productSku = productSku;
        this.productName = productName;
        this.productAmount = productAmount;
        this.productData = productData;
        this.loyalityData = loyalityData;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getProductSku() {
        return productSku;
    }

    public void setProductSku(Long productSku) {
        this.productSku = productSku;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Long getProductAmount() {
        return productAmount;
    }

    public void setProductAmount(Long productAmount) {
        this.productAmount = productAmount;
    }

    public String getProductData() {
        return productData;
    }

    public void setProductData(String productData) {
        this.productData = productData;
    }

    public String getLoyalityData() {
        return loyalityData;
    }

    public void setLoyalityData(String loyalityData) {
        this.loyalityData = loyalityData;
    }

    @Override
    public String toString() {
        return "ProductData{" +
                "productId=" + productId +
                ", productSku=" + productSku +
                ", productName='" + productName + '\'' +
                ", productAmount=" + productAmount +
                ", productData='" + productData + '\'' +
                ", loyalityData='" + loyalityData + '\'' +
                '}';
    }
}
