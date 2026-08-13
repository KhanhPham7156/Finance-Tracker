package com.khanhpham.financetracker.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khanhpham.financetracker.model.enums.CategoryType;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateCategoryRequest {

    @Size(max = 100, message = "Category name must not exceed 100 characters")
    private String name;

    private CategoryType type;

    @JsonProperty("parent_category_id")
    @JsonAlias({"parentCategoryId", "parentId", "parent_id"})
    private Long parentCategoryId;

    @Size(max = 50, message = "Icon name must not exceed 50 characters")
    private String icon;

    @Size(max = 7, message = "Color code must not exceed 7 characters")
    private String color;
}
