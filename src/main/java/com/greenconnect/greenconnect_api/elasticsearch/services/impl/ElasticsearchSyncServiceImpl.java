package com.greenconnect.greenconnect_api.elasticsearch.services.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.greenconnect.greenconnect_api.elasticsearch.entities.EsProduct;
import com.greenconnect.greenconnect_api.elasticsearch.entities.EsProductImage;
import com.greenconnect.greenconnect_api.elasticsearch.entities.EsProductVariant;
import com.greenconnect.greenconnect_api.elasticsearch.repositories.EsProductRepository;
import com.greenconnect.greenconnect_api.elasticsearch.services.ElasticsearchSyncService;
import com.greenconnect.greenconnect_api.entities.Product;
import com.greenconnect.greenconnect_api.entities.ProductImage;
import com.greenconnect.greenconnect_api.entities.ProductVariant;
import com.greenconnect.greenconnect_api.repositories.ProductRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ElasticsearchSyncServiceImpl - Implementation đồng bộ dữ liệu MySQL → Elasticsearch
 * 
 * ✅ ĐƠN GIẢN, DỮ LIỆU Y HỆT MySQL
 * ✅ ASYNC để không ảnh hưởng performance API chính
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ElasticsearchSyncServiceImpl implements ElasticsearchSyncService {
    
    private final ProductRepository productRepository;
    private final EsProductRepository esProductRepository;
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public void syncProduct(UUID productId) {
        log.info("🔄 [ES SYNC] Đồng bộ Product: {}", productId);
        
        try {
            // 1. Lấy Product từ MySQL
            Optional<Product> productOpt = productRepository.findById(productId);
            if (productOpt.isEmpty()) {
                log.warn("❌ [ES SYNC] Không tìm thấy Product: {}", productId);
                return;
            }
            
            Product product = productOpt.get();
            
            // 2. Convert sang EsProduct
            EsProduct esProduct = convertToEsProduct(product);
            
            // 3. Lưu vào Elasticsearch
            esProductRepository.save(esProduct);
            
            log.info("✅ [ES SYNC] Thành công Product: {}", productId);
            
        } catch (Exception e) {
            log.error("❌ [ES SYNC] Lỗi sync Product {}: {}", productId, e.getMessage(), e);
        }
    }
    
    @Override
    @Async
    public void syncProductVariant(UUID productId) {
        log.info("🔄 [ES SYNC] Đồng bộ ProductVariant của Product: {}", productId);
        // Sync lại toàn bộ product vì variant ảnh hưởng đến giá, stock, ảnh
        syncProduct(productId);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public void syncCategory(UUID categoryId) {
        log.info("🔄 [ES SYNC] Đồng bộ tất cả Products của Category: {}", categoryId);
        
        try {
            // Lấy tất cả products của category này
            List<Product> products = productRepository.findAll().stream()
                    .filter(p -> p.getCategory() != null && p.getCategory().getId().equals(categoryId))
                    .toList();
            
            // Sync từng product
            for (Product product : products) {
                syncProduct(product.getId());
            }
            
            log.info("✅ [ES SYNC] Thành công {} Products của Category: {}", products.size(), categoryId);
            
        } catch (Exception e) {
            log.error("❌ [ES SYNC] Lỗi sync Category {}: {}", categoryId, e.getMessage(), e);
        }
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public void syncSupplier(UUID supplierId) {
        log.info("🔄 [ES SYNC] Đồng bộ tất cả Products của Supplier: {}", supplierId);
        
        try {
            // Lấy tất cả products của supplier này
            List<Product> products = productRepository.findAll().stream()
                    .filter(p -> p.getSupplier() != null && p.getSupplier().getId().equals(supplierId))
                    .toList();
            
            // Sync từng product
            for (Product product : products) {
                syncProduct(product.getId());
            }
            
            log.info("✅ [ES SYNC] Thành công {} Products của Supplier: {}", products.size(), supplierId);
            
        } catch (Exception e) {
            log.error("❌ [ES SYNC] Lỗi sync Supplier {}: {}", supplierId, e.getMessage(), e);
        }
    }
    
    @Override
    @Async
    public void deleteProduct(UUID productId) {
        log.info("🗑️ [ES SYNC] Xóa Product từ Elasticsearch: {}", productId);
        
        try {
            esProductRepository.deleteById(productId.toString());
            log.info("✅ [ES SYNC] Xóa thành công Product: {}", productId);
            
        } catch (Exception e) {
            log.error("❌ [ES SYNC] Lỗi xóa Product {}: {}", productId, e.getMessage(), e);
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public void syncAllProducts() {
        log.info("🔄 [ES SYNC] Đồng bộ TẤT CẢ Products...");
        
        try {
            List<Product> allProducts = productRepository.findAll();
            log.info("📊 [ES SYNC] Tìm thấy {} products để sync", allProducts.size());
            
            for (Product product : allProducts) {
                try {
                    EsProduct esProduct = convertToEsProduct(product);
                    esProductRepository.save(esProduct);
                } catch (Exception e) {
                    log.error("❌ [ES SYNC] Lỗi sync Product {}: {}", product.getId(), e.getMessage());
                }
            }
            
            log.info("✅ [ES SYNC] Hoàn thành sync {} products", allProducts.size());
            
        } catch (Exception e) {
            log.error("❌ [ES SYNC] Lỗi sync all products: {}", e.getMessage(), e);
        }
    }
    
    @Override
    @Async
    public void syncProductFavoriteCount(UUID productId) {
        // Không cần sync gì cả vì isFavorited được tính runtime
        // Method này giữ lại để backward compatibility
        log.debug("🔄 [ES SYNC] syncProductFavoriteCount called for Product: {} (no-op)", productId);
    }
    
    @Override
    public boolean isElasticsearchHealthy() {
        try {
            // Test bằng cách count documents
            long count = esProductRepository.count();
            log.info("🔍 [ES HEALTH] Elasticsearch healthy, {} documents", count);
            return true;
        } catch (Exception e) {
            log.error("❌ [ES HEALTH] Elasticsearch unhealthy: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * 🔧 HELPER: Convert Product entity sang EsProduct
     * ✅ DỮ LIỆU Y HỆT MySQL, KHÔNG PHỨC TẠP
     */
    private EsProduct convertToEsProduct(Product product) {
        
        // Convert images (Product level - NEW)
        List<EsProductImage> esImages = new ArrayList<>();
        if (product.getProductImages() != null) {
            for (ProductImage image : product.getProductImages()) {
                EsProductImage esImage = EsProductImage.builder()
                        .id(image.getId().toString())
                        .productId(product.getId().toString())
                        .mediaType(image.getMediaType().name())
                        .mediaUrl(image.getMediaUrl())
                        .displayOrder(image.getDisplayOrder())
                        .isMain(image.getIsMain())
                        .build();
                esImages.add(esImage);
            }
        }
        
        // Convert variants
        List<EsProductVariant> esVariants = new ArrayList<>();
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        BigDecimal minDiscountedPrice = null;
        BigDecimal maxDiscountedPrice = null;
        BigDecimal defaultPrice = null;
        BigDecimal defaultDiscountedPrice = null;
        Integer totalStock = 0;
        
        if (product.getProductVariants() != null) {
            for (ProductVariant variant : product.getProductVariants()) {
                if (!variant.getIsActive()) continue; // Chỉ tính active variants
                
                EsProductVariant esVariant = convertToEsProductVariant(variant);
                esVariants.add(esVariant);
                
                // Tính min/max price
                if (minPrice == null || variant.getPrice().compareTo(minPrice) < 0) {
                    minPrice = variant.getPrice();
                }
                if (maxPrice == null || variant.getPrice().compareTo(maxPrice) > 0) {
                    maxPrice = variant.getPrice();
                }
                
                // Tính min/max discounted price
                BigDecimal discountedPrice = esVariant.getDiscountedPrice();
                if (minDiscountedPrice == null || discountedPrice.compareTo(minDiscountedPrice) < 0) {
                    minDiscountedPrice = discountedPrice;
                }
                if (maxDiscountedPrice == null || discountedPrice.compareTo(maxDiscountedPrice) > 0) {
                    maxDiscountedPrice = discountedPrice;
                }
                
                // Lấy giá từ variant default (isDefault=true)
                if (variant.getIsDefault() != null && variant.getIsDefault()) {
                    defaultPrice = variant.getPrice();
                    defaultDiscountedPrice = discountedPrice;
                }
                
                // Tính total stock
                totalStock += variant.getStockQuantity();
            }
        }
        
        // Nếu không có variant default, dùng variant đầu tiên hoặc minPrice
        if (defaultPrice == null && !esVariants.isEmpty()) {
            defaultPrice = minPrice;
            defaultDiscountedPrice = minDiscountedPrice;
        }
        
        // Build EsProduct
        EsProduct esProduct = EsProduct.builder()
                .id(product.getId().toString())
                
                // Product basic info
                .name(product.getName())
                .description(product.getDescription())
                .slug(product.getSlug())
                .isActive(product.getIsActive())
                .isFeatured(product.getIsFeatured())
                .averageRating(product.getAverageRating())
                .reviewCount(product.getReviewCount())
                .sellNumber(product.getSellNumber()) // ⚡ Số lượng đã bán
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                
                // Category info
                .categoryId(product.getCategory() != null ? product.getCategory().getId().toString() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                .categoryImageUrl(product.getCategory() != null ? product.getCategory().getImageUrl() : null)
                .categoryDisplayOrder(product.getCategory() != null ? product.getCategory().getDisplayOrder() : null)
                .categoryIsActive(product.getCategory() != null ? product.getCategory().getIsActive() : null)
                
                // Supplier info
                .supplierId(product.getSupplier() != null ? product.getSupplier().getId().toString() : null)
                .supplierName(product.getSupplier() != null ? product.getSupplier().getName() : null)
                .supplierEmail(product.getSupplier() != null ? product.getSupplier().getEmail() : null)
                .supplierPhone(product.getSupplier() != null ? product.getSupplier().getPhoneNumber() : null)
                .supplierLogoUrl(product.getSupplier() != null ? product.getSupplier().getLogoUrl() : null)
                .supplierIsActive(product.getSupplier() != null ? product.getSupplier().getIsActive() : null)
                
                // Variants
                .variants(esVariants)
                
                // Images (Product level)
                .images(esImages)
                
                // Computed fields
                .minPrice(minPrice != null ? minPrice : BigDecimal.ZERO)
                .maxPrice(maxPrice != null ? maxPrice : BigDecimal.ZERO)
                .minDiscountedPrice(minDiscountedPrice != null ? minDiscountedPrice : BigDecimal.ZERO)
                .maxDiscountedPrice(maxDiscountedPrice != null ? maxDiscountedPrice : BigDecimal.ZERO)
                .defaultPrice(defaultPrice != null ? defaultPrice : BigDecimal.ZERO)
                .defaultDiscountedPrice(defaultDiscountedPrice != null ? defaultDiscountedPrice : BigDecimal.ZERO)
                .totalStock(totalStock)
                .inStock(totalStock > 0)
                .mainImageUrl(product.getMainImageUrl()) // Dùng cached field từ Product
                
                .build();
        
        // Build search text
        esProduct.buildSearchText();
        
        return esProduct;
    }
    
    /**
     * 🔧 HELPER: Convert ProductVariant entity sang EsProductVariant
     */
    private EsProductVariant convertToEsProductVariant(ProductVariant variant) {
        
        EsProductVariant esVariant = EsProductVariant.builder()
                .id(variant.getId().toString())
                .name(variant.getName())
                .sku(variant.getSku())
                .price(variant.getPrice())
                .discountPercentage(variant.getDiscountPercentage())
                .stockQuantity(variant.getStockQuantity())
                .unit(variant.getUnit())
                .isActive(variant.getIsActive())
                .isDefault(variant.getIsDefault())
                .build();
        
        // Tính discounted price
        esVariant.calculateDiscountedPrice();
        
        return esVariant;
    }
}