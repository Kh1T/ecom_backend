package com.ecommerce.ecom_backend.service;

import com.ecommerce.ecom_backend.dto.*;
import com.ecommerce.ecom_backend.entity.*;
import com.ecommerce.ecom_backend.enums.ProductStatus;
import com.ecommerce.ecom_backend.exception.BusinessException;
import com.ecommerce.ecom_backend.exception.DuplicateResourceException;
import com.ecommerce.ecom_backend.exception.ErrorCode;
import com.ecommerce.ecom_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecom_backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CloudinaryService cloudinaryService;

    public AdminProductService(ProductRepository productRepository,
                               CategoryRepository categoryRepository,
                               BrandRepository brandRepository,
                               ProductImageRepository productImageRepository,
                               ProductVariantRepository productVariantRepository,
                               CloudinaryService cloudinaryService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productImageRepository = productImageRepository;
        this.productVariantRepository = productVariantRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @Transactional
    public AdminProductResponse createProduct(AdminProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setStatus(ProductStatus.ACTIVE);

        if (request.sku() != null && !request.sku().isBlank()) {
            validateSku(request.sku(), null);
            product.setSku(request.sku());
        }

        setCategoryAndBrand(product, request.categoryId(), request.brandId());

        Product savedProduct = productRepository.save(product);
        return mapToAdminProductResponse(savedProduct);
    }

    @Transactional
    public AdminProductResponse updateProduct(Long id, AdminProductUpdateRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setStatus(request.status());

        if (request.sku() != null && !request.sku().isBlank()) {
            validateSku(request.sku(), id);
            product.setSku(request.sku());
        }

        setCategoryAndBrand(product, request.categoryId(), request.brandId());

        Product updatedProduct = productRepository.save(product);
        return mapToAdminProductResponse(updatedProduct);
    }

    @Transactional
    public AdminProductResponse updateProductStatus(Long id, ProductStatus status) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        product.setStatus(status);
        Product updatedProduct = productRepository.save(product);
        return mapToAdminProductResponse(updatedProduct);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        product.setStatus(ProductStatus.DELETED);
        productRepository.save(product);
    }

    @Transactional
    public ProductImageResponse addProductImage(Long productId, MultipartFile file, Integer sortOrder) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        String imageUrl = cloudinaryService.uploadImage(file, "products/" + productId);

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setImageUrl(imageUrl);
        image.setSortOrder(sortOrder);

        ProductImage savedImage = productImageRepository.save(image);
        return mapToProductImageResponse(savedImage);
    }

    @Transactional
    public void deleteProductImage(Long productId, Long imageId) {
        ProductImage image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));

        if (!image.getProduct().getId().equals(productId)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Image does not belong to this product");
        }

        productImageRepository.delete(image);
    }

    @Transactional
    public ProductVariantResponse createProductVariant(Long productId, ProductVariantRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        if (request.sku() != null && !request.sku().isBlank()) {
            validateVariantSku(request.sku(), null);
        }

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setVariantName(request.variantName());
        variant.setSku(request.sku());
        variant.setPriceAdjustment(request.priceAdjustment());
        variant.setStockQuantity(request.stockQuantity());

        ProductVariant savedVariant = productVariantRepository.save(variant);
        return mapToProductVariantResponse(savedVariant);
    }

    @Transactional
    public ProductVariantResponse updateProductVariant(Long productId, Long variantId, ProductVariantUpdateRequest request) {
        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));

        if (!variant.getProduct().getId().equals(productId)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Variant does not belong to this product");
        }

        if (request.sku() != null && !request.sku().isBlank()) {
            validateVariantSku(request.sku(), variantId);
            variant.setSku(request.sku());
        }

        variant.setVariantName(request.variantName());
        variant.setPriceAdjustment(request.priceAdjustment());
        variant.setStockQuantity(request.stockQuantity());

        ProductVariant updatedVariant = productVariantRepository.save(variant);
        return mapToProductVariantResponse(updatedVariant);
    }

    @Transactional(readOnly = true)
    public AdminProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return mapToAdminProductResponse(product);
    }

    private void setCategoryAndBrand(Product product, Long categoryId, Long brandId) {
        if (categoryId != null) {
            Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            product.setCategoryEntity(category);
        } else {
            product.setCategoryEntity(null);
        }

        if (brandId != null) {
            Brand brand = brandRepository.findById(brandId)
                    .orElseThrow(() -> new ResourceNotFoundException("Brand not found"));
            product.setBrand(brand);
        }
    }

    private void validateSku(String sku, Long excludeProductId) {
        productRepository.findBySku(sku).ifPresent(existing -> {
            if (excludeProductId == null || !existing.getId().equals(excludeProductId)) {
                throw new DuplicateResourceException("SKU already exists");
            }
        });
    }

    private void validateVariantSku(String sku, Long excludeVariantId) {
        productVariantRepository.findBySku(sku).ifPresent(existing -> {
            if (excludeVariantId == null || !existing.getId().equals(excludeVariantId)) {
                throw new DuplicateResourceException("Variant SKU already exists");
            }
        });
    }

    private AdminProductResponse mapToAdminProductResponse(Product product) {
        List<ProductImageResponse> images = productImageRepository
                .findByProductIdOrderBySortOrderAsc(product.getId()).stream()
                .map(this::mapToProductImageResponse)
                .collect(Collectors.toList());

        List<ProductVariantResponse> variants = productVariantRepository
                .findByProductId(product.getId()).stream()
                .map(this::mapToProductVariantResponse)
                .collect(Collectors.toList());

        return new AdminProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getSku(),
                product.getStatus(),
                product.getCategoryEntity() != null ? product.getCategoryEntity().getId() : null,
                product.getCategoryEntity() != null ? product.getCategoryEntity().getName() : null,
                product.getBrand() != null ? product.getBrand().getId() : null,
                product.getBrand() != null ? product.getBrand().getName() : null,
                product.getCreatedAt(),
                product.getUpdatedAt(),
                images,
                variants
        );
    }

    private ProductImageResponse mapToProductImageResponse(ProductImage image) {
        return new ProductImageResponse(
                image.getId(),
                image.getProduct().getId(),
                image.getImageUrl(),
                image.getSortOrder(),
                image.getCreatedAt(),
                image.getUpdatedAt()
        );
    }

    private ProductVariantResponse mapToProductVariantResponse(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(),
                variant.getProduct().getId(),
                variant.getVariantName(),
                variant.getSku(),
                variant.getPriceAdjustment(),
                variant.getStockQuantity(),
                variant.getCreatedAt(),
                variant.getUpdatedAt()
        );
    }
}
