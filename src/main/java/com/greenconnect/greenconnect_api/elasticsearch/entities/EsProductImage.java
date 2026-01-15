package com.greenconnect.greenconnect_api.elasticsearch.entities;

import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * EsProductImage - Elasticsearch nested object giống ProductImage trong MySQL
 * 
 * ✅ ĐỒNG BỘ HOÀN TOÀN với ProductImage entity
 * ✅ DỮ LIỆU GIỐNG Y HỆT MySQL để dễ kiểm soát
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter 
public class EsProductImage {
    
    @Field(type = FieldType.Keyword)
    private String id; // UUID as String
    
    @Field(type = FieldType.Keyword)
    private String productId; // UUID của product chứa image này
    
    @Field(type = FieldType.Keyword)
    private String mediaType; // IMAGE, VIDEO từ MediaType enum
    
    @Field(type = FieldType.Keyword)
    private String mediaUrl; // URL của ảnh/video
    
    @Field(type = FieldType.Integer)
    private Integer displayOrder; // Thứ tự hiển thị
    
    @Field(type = FieldType.Boolean)
    private Boolean isMain; // Ảnh chính hay không
}