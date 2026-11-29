package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.enums.CategoryType;

import java.util.List;

public interface AdminCategoriesService {

    CategoryResponse createDefaultCategory(CreateCategoryRequest request);

    List<CategoryResponse> getDefaultCategories(CategoryType type, Boolean tree, Boolean includeDeleted);

    CategoryResponse updateDefaultCategory(Long id, UpdateCategoryRequest request);

    void deleteDefaultCategory(Long id);

    void restoreDefaultCategory(Long id);

    int seedDefaultCategories(boolean override);
}
