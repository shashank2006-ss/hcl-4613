
package com.ecommerce.productservice.dto.response;

import com.ecommerce.productservice.entity.Category;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        Long parentId,
        boolean active
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getParent() != null ? category.getParent().getId() : null,
                category.isActive()
        );
    }
}