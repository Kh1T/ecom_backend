package com.ecommerce.ecom_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record ProductImageRequest(
        @NotBlank(message = "Image URL is required") String imageUrl,
        Integer sortOrder
) {
    public ProductImageRequest {
        sortOrder = sortOrder == null ? 0 : sortOrder;
    }
}
