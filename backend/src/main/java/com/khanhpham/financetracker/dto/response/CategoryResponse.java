package com.khanhpham.financetracker.dto.response;

import com.khanhpham.financetracker.model.enums.CategoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryResponse {
    private Long id;
    private Long userId;
    private String name;
    private CategoryType type;
    private String icon;
    private String color;
    private Boolean isDefault;
    private Long parentId;
    private List<CategoryResponse> subcategories;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
