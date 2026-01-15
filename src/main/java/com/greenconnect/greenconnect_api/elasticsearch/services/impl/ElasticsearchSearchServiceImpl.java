package com.greenconnect.greenconnect_api.elasticsearch.services.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.greenconnect.greenconnect_api.elasticsearch.entities.EsProduct;
import com.greenconnect.greenconnect_api.elasticsearch.repositories.EsProductRepository;
import com.greenconnect.greenconnect_api.elasticsearch.services.ElasticsearchSearchService;
import com.greenconnect.greenconnect_api.enums.PriceRange;
import com.greenconnect.greenconnect_api.enums.ProductSortType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ElasticsearchSearchServiceImpl - Implementation tìm kiếm Elasticsearch
 * 
 * ✅ TÌM KIẾM ĐƠN GIẢN, POWERFUL
 * ✅ SỬ DỤNG DỮ LIỆU Y HỆT MySQL
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ElasticsearchSearchServiceImpl implements ElasticsearchSearchService {
    
    private final EsProductRepository esProductRepository;
    private final ElasticsearchOperations elasticsearchOperations;
    
    @Override
    public Page<EsProduct> searchProducts(String keyword, int page, int size) {
        log.info("🔍 [ES SEARCH] Tìm kiếm: '{}' (page: {}, size: {})", keyword, page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
            
            if (!StringUtils.hasText(keyword)) {
                // Không có keyword → trả về tất cả active products
                return esProductRepository.findByIsActiveTrue(pageable);
            }
            
            // ✅ FIX: Sử dụng Criteria query thay vì wildcard query
            Criteria criteria = new Criteria("isActive").is(true)
                    .and(new Criteria("searchText").matches(keyword.trim()));
            
            CriteriaQuery query = new CriteriaQuery(criteria, pageable);
            SearchHits<EsProduct> searchHits = elasticsearchOperations.search(query, EsProduct.class);
            
            List<EsProduct> products = searchHits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .toList();
            
            return new org.springframework.data.domain.PageImpl<>(
                products, pageable, searchHits.getTotalHits()
            );
            
        } catch (Exception e) {
            log.error("❌ [ES SEARCH] Lỗi tìm kiếm '{}': {}", keyword, e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public Page<EsProduct> advancedSearch(String keyword, List<UUID> categoryIds, List<UUID> supplierIds, 
                                         PriceRange priceRange, Boolean inStock, 
                                         ProductSortType sortBy, int page, int size) {
        
        log.info("🔍 [ES ADVANCED] keyword='{}', categories={}, suppliers={}, priceRange={}, inStock={}, sortBy={}", 
                keyword, categoryIds, supplierIds, priceRange, inStock, sortBy);
        
        try {
            // Build criteria query - BẮT ĐẦU VỚI isActive = true
            Criteria criteria = new Criteria("isActive").is(true);
            
            // Keyword search - Fuzzy search trên searchText
            if (StringUtils.hasText(keyword)) {
                String cleanKeyword = keyword.trim().replaceAll("[*\"\\\\]", "");
                criteria = criteria.and("searchText").matches("*" + cleanKeyword + "*");
            }
            
            // Category filter - LOGIC OR (bất kỳ category nào trong danh sách)
            if (categoryIds != null && !categoryIds.isEmpty()) {
                List<String> categoryIdStrs = categoryIds.stream()
                        .map(UUID::toString)
                        .toList();
                criteria = criteria.and("categoryId").in(categoryIdStrs);
            }
            
            // Supplier filter - LOGIC OR (bất kỳ supplier nào trong danh sách)
            if (supplierIds != null && !supplierIds.isEmpty()) {
                List<String> supplierIdStrs = supplierIds.stream()
                        .map(UUID::toString)
                        .toList();
                criteria = criteria.and("supplierId").in(supplierIdStrs);
            }
            
            // Price range filter - SỬ DỤNG ENUM
            if (priceRange != null && priceRange != PriceRange.ALL) {
                BigDecimal minPrice = priceRange.getMinPrice();
                BigDecimal maxPrice = priceRange.getMaxPrice();
                
                if (minPrice != null && maxPrice != null) {
                    criteria = criteria.and("minDiscountedPrice").between(minPrice, maxPrice);
                } else if (minPrice != null) {
                    criteria = criteria.and("minDiscountedPrice").greaterThanEqual(minPrice);
                } else if (maxPrice != null) {
                    criteria = criteria.and("minDiscountedPrice").lessThanEqual(maxPrice);
                }
            }
            
            // Stock filter
            if (inStock != null && inStock) {
                criteria = criteria.and("inStock").is(true);
            }
            
            // Build sort - SỬ DỤNG ENUM
            Sort sort = buildSortFromEnum(sortBy);
            Pageable pageable = PageRequest.of(page, size, sort);
            
            // Execute search với CriteriaQuery
            CriteriaQuery query = new CriteriaQuery(criteria, pageable);
            SearchHits<EsProduct> searchHits = elasticsearchOperations.search(query, EsProduct.class);
            
            // Convert sang Page
            List<EsProduct> products = searchHits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .toList();
            
            return new org.springframework.data.domain.PageImpl<>(
                products, pageable, searchHits.getTotalHits()
            );
            
        } catch (Exception e) {
            log.error("❌ [ES ADVANCED] Lỗi advanced search: {}", e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public Page<EsProduct> searchByCategory(UUID categoryId, int page, int size) {
        log.info("🔍 [ES CATEGORY] Category: {} (page: {}, size: {})", categoryId, page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            return esProductRepository.findByCategoryIdAndIsActiveTrue(categoryId.toString(), pageable);
            
        } catch (Exception e) {
            log.error("❌ [ES CATEGORY] Lỗi search category {}: {}", categoryId, e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public Page<EsProduct> searchBySupplier(UUID supplierId, int page, int size) {
        log.info("🔍 [ES SUPPLIER] Supplier: {} (page: {}, size: {})", supplierId, page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            return esProductRepository.findBySupplierIdAndIsActiveTrue(supplierId.toString(), pageable);
            
        } catch (Exception e) {
            log.error("❌ [ES SUPPLIER] Lỗi search supplier {}: {}", supplierId, e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public Page<EsProduct> searchByPriceRange(BigDecimal minPrice, BigDecimal maxPrice, int page, int size) {
        log.info("🔍 [ES PRICE] Price: {}~{} (page: {}, size: {})", minPrice, maxPrice, page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            return esProductRepository.findByPriceRangeAndIsActiveTrue(minPrice, maxPrice, pageable);
            
        } catch (Exception e) {
            log.error("❌ [ES PRICE] Lỗi search price {}~{}: {}", minPrice, maxPrice, e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public List<String> getSearchSuggestions(String keyword, int limit) {
        log.info("🔍 [ES SUGGEST] Keyword: '{}' (limit: {})", keyword, limit);
        
        try {
            if (!StringUtils.hasText(keyword) || keyword.length() < 2) {
                return new ArrayList<>();
            }
            
            // ✅ FIX: Sử dụng Criteria query thay vì wildcard query
            Pageable pageable = PageRequest.of(0, limit);
            Criteria criteria = new Criteria("isActive").is(true)
                    .and(new Criteria("name").matches(keyword.trim()));
            
            CriteriaQuery query = new CriteriaQuery(criteria, pageable);
            SearchHits<EsProduct> searchHits = elasticsearchOperations.search(query, EsProduct.class);
            
            return searchHits.getSearchHits().stream()
                    .map(hit -> hit.getContent().getName())
                    .distinct()
                    .toList();
            
        } catch (Exception e) {
            log.error("❌ [ES SUGGEST] Lỗi get suggestions '{}': {}", keyword, e.getMessage(), e);
            return new ArrayList<>();
        }
    }
    
    @Override
    public List<EsProduct> getFeaturedProducts(int limit) {
        log.info("🔍 [ES FEATURED] Limit: {}", limit);
        
        try {
            Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "averageRating", "reviewCount"));
            Page<EsProduct> products = esProductRepository.findByIsFeaturedTrueAndIsActiveTrue(pageable);
            
            return products.getContent();
            
        } catch (Exception e) {
            log.error("❌ [ES FEATURED] Lỗi get featured products: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }
    
    @Override
    public List<EsProduct> getPopularProducts(int limit) {
        log.info("🔍 [ES POPULAR] Limit: {}", limit);
        
        try {
            Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "reviewCount", "averageRating"));
            Page<EsProduct> products = esProductRepository.findByIsActiveTrue(pageable);
            
            return products.getContent();
            
        } catch (Exception e) {
            log.error("❌ [ES POPULAR] Lỗi get popular products: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }
    
    @Override
    public Page<EsProduct> getInStockProducts(Pageable pageable) {
        log.info("🔍 [ES IN-STOCK] Pageable: {}", pageable);
        
        try {
            return esProductRepository.findByInStockTrueAndIsActiveTrue(pageable);
            
        } catch (Exception e) {
            log.error("❌ [ES IN-STOCK] Lỗi get in-stock products: {}", e.getMessage(), e);
            return Page.empty();
        }
    }
    
    @Override
    public long getTotalProducts() {
        try {
            return esProductRepository.countByIsActiveTrue();
        } catch (Exception e) {
            log.error("❌ [ES COUNT] Lỗi count products: {}", e.getMessage(), e);
            return 0;
        }
    }
    
    /**
     * 🔧 HELPER: Build Sort từ ProductSortType enum
     */
    private Sort buildSortFromEnum(ProductSortType sortBy) {
        if (sortBy == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt"); // Mặc định: mới nhất
        }
        
        return switch (sortBy) {
            case PRICE_ASC -> Sort.by(Sort.Direction.ASC, "minDiscountedPrice");
            case PRICE_DESC -> Sort.by(Sort.Direction.DESC, "minDiscountedPrice");
            case NAME_ASC -> Sort.by(Sort.Direction.ASC, "name.keyword");
            case NAME_DESC -> Sort.by(Sort.Direction.DESC, "name.keyword");
            case NEWEST -> Sort.by(Sort.Direction.DESC, "createdAt");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt");
            case RATING_ASC -> Sort.by(Sort.Direction.ASC, "averageRating");
            case RATING_DESC -> Sort.by(Sort.Direction.DESC, "averageRating");
        };
    }
}