package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.*;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.CategoriesService;
import com.khanhpham.financetracker.util.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriesServiceImpl implements CategoriesService {

    private final CategoriesRepository categoriesRepository;
    private final UsersRepository usersRepository;

    @Override
    @Transactional
    public CategoryResponse createCategory(String username, CreateCategoryRequest request) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        String categoryName = request.getName().trim();
        Categories parentCategory = null;

        if (request.getParentCategoryId() != null) {
            parentCategory = categoriesRepository.findByIdAndDeletedAtIsNull(request.getParentCategoryId())
                    .orElseThrow(() -> new CategoryNotFoundException("Parent category not found with id: " + request.getParentCategoryId()));

            boolean isUserOwned = parentCategory.getUser() != null && parentCategory.getUser().getId().equals(user.getId());
            boolean isDefault = Boolean.TRUE.equals(parentCategory.getIsDefault());

            if (!isUserOwned && !isDefault) {
                throw new CategoryNotFoundException("Parent category not found with id: " + request.getParentCategoryId());
            }

            if (parentCategory.getType() != request.getType()) {
                throw new CategoryTypeMismatchException(
                        String.format("Subcategory type (%s) must match parent category type (%s)", request.getType(), parentCategory.getType())
                );
            }

            if (parentCategory.getParentCategory() != null) {
                throw new InvalidCategoryHierarchyException("Subcategories cannot have subcategories (maximum 2-level hierarchy allowed)");
            }
        }

        boolean exists = (parentCategory != null)
                ? categoriesRepository.existsByUserIdAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(user.getId(), parentCategory.getId(), request.getType(), categoryName)
                : categoriesRepository.existsByUserIdAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(user.getId(), request.getType(), categoryName);

        if (exists) {
            throw new CategoryAlreadyExistsException("Category with name '" + categoryName + "' already exists");
        }

        Categories category = Categories.builder()
                .user(user)
                .parentCategory(parentCategory)
                .name(categoryName)
                .type(request.getType())
                .icon(request.getIcon())
                .color(request.getColor())
                .isDefault(false)
                .build();

        Categories savedCategory = categoriesRepository.save(category);
        return CategoryMapper.toCategoryResponse(savedCategory);
    }

    @Override
    public List<CategoryResponse> getCategories(String username, CategoryType type, Boolean tree) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        List<Categories> categoriesList = (type != null)
                ? categoriesRepository.findAllAccessibleCategoriesWithType(user.getId(), type)
                : categoriesRepository.findAllAccessibleCategories(user.getId());

        if (Boolean.TRUE.equals(tree)) {
            return buildCategoryTree(categoriesList);
        }

        return categoriesList.stream()
                .map(CategoryMapper::toCategoryResponse)
                .toList();
    }

    private List<CategoryResponse> buildCategoryTree(List<Categories> categoriesList) {
        Map<Long, List<Categories>> childrenByParentId = categoriesList.stream()
                .filter(c -> c.getParentCategory() != null)
                .collect(groupingBy(c -> c.getParentCategory().getId()));

        List<Categories> rootCategories = categoriesList.stream()
                .filter(c -> c.getParentCategory() == null)
                .toList();

        return rootCategories.stream()
                .map(root -> mapToTreeResponse(root, childrenByParentId))
                .toList();
    }

    private CategoryResponse mapToTreeResponse(Categories category, Map<Long, List<Categories>> childrenByParentId) {
        List<Categories> children = childrenByParentId.getOrDefault(category.getId(), List.of());
        List<CategoryResponse> subcategoryResponses = children.stream()
                .map(child -> mapToTreeResponse(child, childrenByParentId))
                .toList();

        return CategoryMapper.toCategoryResponse(category, subcategoryResponses.isEmpty() ? null : subcategoryResponses);
    }
}
