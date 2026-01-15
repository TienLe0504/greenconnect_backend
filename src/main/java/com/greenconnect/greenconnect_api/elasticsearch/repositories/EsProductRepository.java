package com.greenconnect.greenconnect_api.elasticsearch.repositories;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import com.greenconnect.greenconnect_api.elasticsearch.entities.EsProduct;

/**
 * EsProductRepository - Repository đơn giản cho Elasticsearch
 * 
 * ✅ QUERY ĐƠN GIẢN, SPRING DATA TỰ GENERATE
 * ✅ THEO NAMING CONVENTION
 */
@Repository
public interface EsProductRepository extends ElasticsearchRepository<EsProduct, String> {
    
    /**
     * 🔍 BASIC QUERIES - Spring Data tự generate
     */
    
    // Tìm tất cả active products
    Page<EsProduct> findByIsActiveTrue(Pageable pageable);
    
    // Tìm theo tên
    Page<EsProduct> findByNameContainingIgnoreCase(String name, Pageable pageable);
    Page<EsProduct> findByNameContainingIgnoreCaseAndIsActiveTrue(String name, Pageable pageable);
    
    // Tìm theo search text
    Page<EsProduct> findBySearchTextContainingIgnoreCaseAndIsActiveTrue(String searchText, Pageable pageable);
    
    // Tìm theo category
    Page<EsProduct> findByCategoryIdAndIsActiveTrue(String categoryId, Pageable pageable);
    
    // Tìm theo supplier
    Page<EsProduct> findBySupplierIdAndIsActiveTrue(String supplierId, Pageable pageable);
    
    // Tìm theo khoảng giá
    Page<EsProduct> findByMinDiscountedPriceBetweenAndIsActiveTrue(
            BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);
    
    // Alias cho price range
    default Page<EsProduct> findByPriceRangeAndIsActiveTrue(
            BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        return findByMinDiscountedPriceBetweenAndIsActiveTrue(minPrice, maxPrice, pageable);
    }
    
    // Tìm featured products
    Page<EsProduct> findByIsFeaturedTrueAndIsActiveTrue(Pageable pageable);
    
    // Tìm in-stock products
    Page<EsProduct> findByInStockTrueAndIsActiveTrue(Pageable pageable);
    
    // Count products
    long countByIsActiveTrue();
}