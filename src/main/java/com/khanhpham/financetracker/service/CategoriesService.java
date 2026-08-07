package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.enums.CategoryType;

import java.util.List;

public interface CategoriesService {
    List<CategoryResponse> getCategories(String username, CategoryType type, Boolean tree);
}
