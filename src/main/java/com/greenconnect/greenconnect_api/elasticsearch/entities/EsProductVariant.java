package com.greenconnect.greenconnect_api.elasticsearch.entities;

import java.math.BigDecimal;

import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * EsProductVariant - Elasticsearch nested object giống ProductVariant trong MySQL
 * 
 * ✅ ĐỒNG BỘ HOÀN TOÀN với ProductVariant entity
 * ✅ DỮ LIỆU GIỐNG Y HỆT MySQL để dễ kiểm soát
 * ℹ️ NOTE: ProductVariant không có ảnh riêng, ảnh được lưu ở Product level
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter 
public class EsProductVariant {
    
    @Field(type = FieldType.Keyword)
    private String id; // UUID as String
    
    @Field(type = FieldType.Text)
    private String name;
    
    @Field(type = FieldType.Keyword)
    private String sku;
    
    @Field(type = FieldType.Double)
    private BigDecimal price;
    
    @Field(type = FieldType.Double)
    private BigDecimal discountPercentage;
    
    @Field(type = FieldType.Integer)
    private Integer stockQuantity;
    
    @Field(type = FieldType.Keyword)
    private String unit;
    
    @Field(type = FieldType.Boolean)
    private Boolean isActive;
    
    @Field(type = FieldType.Boolean)
    private Boolean isDefault;
    
    // ===== COMPUTED FIELDS =====
    @Field(type = FieldType.Double)
    private BigDecimal discountedPrice; // Tính từ price và discountPercentage
    
    @Field(type = FieldType.Double)
    private BigDecimal discountAmount; // Số tiền được giảm
    
    /**
     * Helper method tính discounted price
     */
    public void calculateDiscountedPrice() {
        if (price == null) {
            this.discountedPrice = BigDecimal.ZERO;
            this.discountAmount = BigDecimal.ZERO;
            return;
        }
        
        if (discountPercentage == null || discountPercentage.compareTo(BigDecimal.ZERO) <= 0) {
            this.discountedPrice = price;
            this.discountAmount = BigDecimal.ZERO;
            return;
        }
        
        // Tính discount amount = price * discountPercentage / 100
        BigDecimal discount = price.multiply(discountPercentage).divide(new BigDecimal("100"));
        this.discountAmount = discount;
        this.discountedPrice = price.subtract(discount);
    }
}