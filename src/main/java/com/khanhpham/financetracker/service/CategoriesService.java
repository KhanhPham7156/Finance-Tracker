package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.enums.CategoryType;

import java.util.List;

public interface CategoriesService {
    CategoryResponse createCategory(String username, CreateCategoryRequest request);
    List<CategoryResponse> getCategories(String username, CategoryType type, Boolean tree);
    CategoryResponse updateCategory(String username, Long id, UpdateCategoryRequest request);
    void deleteCategory(String username, Long id);
}
