package com.example.batchprocessing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductLoyalityProcessor implements ItemProcessor<ProductData, ProductData> {

    private static final Logger log = LoggerFactory.getLogger(ProductLoyalityProcessor.class);

    private final JdbcTemplate jdbcTemplate;

    public ProductLoyalityProcessor(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ProductData process(ProductData item) {
        validateProduct(item);

        List<String> loyalityRows = jdbcTemplate.query(
                "SELECT loyality_data FROM loyality_data WHERE product_sku = ?",
                (rs, rowNum) -> rs.getString("loyality_data"),
                item.getProductSku()
        );

        String loyalityData = loyalityRows.isEmpty()
                ? "NO_LOYALITY_DATA"
                : loyalityRows.get(0);

        item.setLoyalityData(loyalityData);

        String sourceProductData = item.getProductData() == null ? "" : item.getProductData();
        item.setProductData(sourceProductData + " | enriched_with=" + loyalityData);

        log.info(
                "Product enriched: productId={}, productSku={}, loyalityData={}",
                item.getProductId(),
                item.getProductSku(),
                item.getLoyalityData()
        );

        return item;
    }

    private void validateProduct(ProductData item) {
        if (item.getProductId() == null) {
            throw new IllegalArgumentException("productId is required");
        }

        if (item.getProductSku() == null) {
            throw new IllegalArgumentException("productSku is required for productId=" + item.getProductId());
        }

        if (item.getProductName() == null || item.getProductName().isBlank()) {
            throw new IllegalArgumentException("productName is required for productId=" + item.getProductId());
        }

        if (item.getProductAmount() == null || item.getProductAmount() < 0) {
            throw new IllegalArgumentException("productAmount must be non-negative for productId=" + item.getProductId());
        }
    }
}
