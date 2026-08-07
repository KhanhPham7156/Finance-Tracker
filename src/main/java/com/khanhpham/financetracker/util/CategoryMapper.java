package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.Categories;

import java.util.List;

public class CategoryMapper {

    private CategoryMapper() {
        // Utility class, prevent instantiation
    }

    public static CategoryResponse toCategoryResponse(Categories category) {
        return toCategoryResponse(category, null);
    }

    public static CategoryResponse toCategoryResponse(Categories category, List<CategoryResponse> subcategories) {
        if (category == null) {
            return null;
        }
        return CategoryResponse.builder()
                .id(category.getId())
                .userId(category.getUser() != null ? category.getUser().getId() : null)
                .name(category.getName())
                .type(category.getType())
                .icon(category.getIcon())
                .color(category.getColor())
                .isDefault(category.getIsDefault())
                .parentId(category.getParentCategory() != null ? category.getParentCategory().getId() : null)
                .subcategories(subcategories)
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
