package com.greenconnect.greenconnect_api.elasticsearch.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.MultiField;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * EsProduct - Elasticsearch entity giống Product trong MySQL
 * 
 * ✅ ĐỒNG BỘ HOÀN TOÀN với Product entity
 * ✅ DỮ LIỆU GIỐNG Y HỆT MySQL để dễ kiểm soát
 */
@Document(indexName = "esproduct2")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
public class EsProduct {

    @Id
    private String id; // UUID as String for Elasticsearch
    
    // ===== BASIC PRODUCT INFO (giống Product entity) =====
  // File: EsProduct.java - GIỮ NGUYÊN NHƯ NÀY
@MultiField(
    mainField = @Field(type = FieldType.Text, analyzer = "standard"),
    otherFields = {
        @InnerField(suffix = "keyword", type = FieldType.Keyword)
    }
)
private String name;
    @Field(type = FieldType.Text, analyzer = "standard")
    private String description;
    
    @Field(type = FieldType.Keyword)
    private String slug;
    
    @Field(type = FieldType.Boolean)
    private Boolean isActive;
    
    @Field(type = FieldType.Boolean)
    private Boolean isFeatured;
    
    @Field(type = FieldType.Double)
    private BigDecimal averageRating;
    
    @Field(type = FieldType.Integer)
    private Integer reviewCount;
    
    @Field(type = FieldType.Long)
    private Long sellNumber; // Số lượng đã bán (đồng bộ với Product entity)
    
    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private LocalDateTime createdAt;
    
    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private LocalDateTime updatedAt;
    
    // ===== CATEGORY INFO (từ Category entity) =====
    @Field(type = FieldType.Keyword)
    private String categoryId;
    
    @Field(type = FieldType.Text, analyzer = "standard")
    private String categoryName;
    
    @Field(type = FieldType.Keyword)
    private String categoryImageUrl;
    
    @Field(type = FieldType.Integer)
    private Integer categoryDisplayOrder;
    
    @Field(type = FieldType.Boolean)
    private Boolean categoryIsActive;
    
    // ===== SUPPLIER INFO (từ Supplier entity) =====
    @Field(type = FieldType.Keyword)
    private String supplierId;
    
    @Field(type = FieldType.Text, analyzer = "standard")
    private String supplierName;
    
    @Field(type = FieldType.Keyword)
    private String supplierEmail;
    
    @Field(type = FieldType.Keyword)
    private String supplierPhone;
    
    @Field(type = FieldType.Keyword)
    private String supplierLogoUrl;
    
    @Field(type = FieldType.Boolean)
    private Boolean supplierIsActive;
    
    // ===== VARIANTS INFO (từ ProductVariant entities) =====
    @Field(type = FieldType.Nested)
    private List<EsProductVariant> variants;
    
    // ===== IMAGES INFO (từ ProductImage entities - Product level) =====
    @Field(type = FieldType.Nested)
    private List<EsProductImage> images;
    
    // ===== COMPUTED FIELDS (tính từ variants) =====
    @Field(type = FieldType.Double)
    private BigDecimal minPrice;
    
    @Field(type = FieldType.Double)
    private BigDecimal maxPrice;
    
    @Field(type = FieldType.Double)
    private BigDecimal minDiscountedPrice;
    
    @Field(type = FieldType.Double)
    private BigDecimal maxDiscountedPrice;
    
    // Giá hiển thị mặc định (từ variant có isDefault=true)
    @Field(type = FieldType.Double)
    private BigDecimal defaultPrice;
    
    @Field(type = FieldType.Double)
    private BigDecimal defaultDiscountedPrice;
    
    @Field(type = FieldType.Integer)
    private Integer totalStock;
    
    @Field(type = FieldType.Boolean)
    private Boolean inStock;
    
    @Field(type = FieldType.Keyword)
    private String mainImageUrl; // Cached từ Product.mainImageUrl
    
    // ===== SEARCH OPTIMIZATION =====
    @Field(type = FieldType.Text, analyzer = "standard")
    private String searchText; // Kết hợp name + description + categoryName + supplierName
    
    /**
     * Helper method để build searchText
     */
    public void buildSearchText() {
        StringBuilder sb = new StringBuilder();
        if (name != null) sb.append(name).append(" ");
        if (description != null) sb.append(description).append(" ");
        if (categoryName != null) sb.append(categoryName).append(" ");
        if (supplierName != null) sb.append(supplierName);
        this.searchText = sb.toString().trim();
    }
}