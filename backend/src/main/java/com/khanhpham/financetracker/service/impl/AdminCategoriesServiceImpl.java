package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.CategoryAlreadyExistsException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.InvalidCategoryHierarchyException;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.service.AdminCategoriesService;
import com.khanhpham.financetracker.util.CategoryMapper;
import com.khanhpham.financetracker.util.DefaultCategoriesSeedData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminCategoriesServiceImpl implements AdminCategoriesService {

    private final CategoriesRepository categoriesRepository;

    @Override
    @Transactional
    public CategoryResponse createDefaultCategory(CreateCategoryRequest request) {
        String categoryName = request.getName().trim();
        Categories parentCategory = null;

        if (request.getParentCategoryId() != null) {
            parentCategory = categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(request.getParentCategoryId())
                    .orElseThrow(() -> new CategoryNotFoundException("Parent category not found with id: " + request.getParentCategoryId()));

            if (parentCategory.getType() != request.getType()) {
                throw new CategoryTypeMismatchException(
                        String.format("Subcategory type (%s) must match parent category type (%s)", request.getType(), parentCategory.getType())
                );
            }

            if (parentCategory.getParentCategory() != null) {
                throw new InvalidCategoryHierarchyException("Subcategories cannot have subcategories (maximum 2-level hierarchy allowed)");
            }

            boolean exists = categoriesRepository.existsByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                    parentCategory.getId(), request.getType(), categoryName);
            if (exists) {
                throw new CategoryAlreadyExistsException("Category with name '" + categoryName + "' already exists under parent category");
            }
        } else {
            boolean exists = categoriesRepository.existsByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                    request.getType(), categoryName);
            if (exists) {
                throw new CategoryAlreadyExistsException("Category with name '" + categoryName + "' already exists");
            }
        }

        Categories category = Categories.builder()
                .user(null)
                .parentCategory(parentCategory)
                .name(categoryName)
                .type(request.getType())
                .icon(request.getIcon())
                .color(request.getColor())
                .isDefault(true)
                .build();

        Categories savedCategory = categoriesRepository.save(category);
        return CategoryMapper.toCategoryResponse(savedCategory);
    }

    @Override
    public List<CategoryResponse> getDefaultCategories(CategoryType type, Boolean tree, Boolean includeDeleted) {
        boolean showDeleted = Boolean.TRUE.equals(includeDeleted);
        List<Categories> categoriesList;

        if (showDeleted) {
            categoriesList = (type != null)
                    ? categoriesRepository.findByIsDefaultTrueAndType(type)
                    : categoriesRepository.findByIsDefaultTrue();
        } else {
            categoriesList = (type != null)
                    ? categoriesRepository.findByIsDefaultTrueAndTypeAndDeletedAtIsNull(type)
                    : categoriesRepository.findByIsDefaultTrueAndDeletedAtIsNull();
        }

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

    @Override
    @Transactional
    public CategoryResponse updateDefaultCategory(Long id, UpdateCategoryRequest request) {
        Categories category = categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(id)
                .orElseThrow(() -> new CategoryNotFoundException("Default category not found with id: " + id));

        CategoryType targetType = (request.getType() != null) ? request.getType() : category.getType();
        validateCategoryTypeChange(category, request.getType());

        Categories newParent = resolveAndValidateParent(category, request.getParentCategoryId(), targetType);
        boolean parentChanged = (request.getParentCategoryId() != null)
                && (category.getParentCategory() == null || !category.getParentCategory().getId().equals(request.getParentCategoryId()));

        String targetName = (request.getName() != null && !request.getName().isBlank())
                ? request.getName().trim()
                : category.getName();

        checkDuplicateCategoryName(category, newParent, targetType, targetName, parentChanged);

        updateCategoryFields(category, targetName, targetType, newParent, request);

        Categories updatedCategory = categoriesRepository.save(category);
        return CategoryMapper.toCategoryResponse(updatedCategory);
    }

    private void validateCategoryTypeChange(Categories category, CategoryType newType) {
        if (newType != null && newType != category.getType()) {
            boolean hasChildren = categoriesRepository.existsByParentCategoryIdAndDeletedAtIsNull(category.getId());
            if (hasChildren) {
                throw new CategoryTypeMismatchException("Cannot change type of category that contains subcategories");
            }
        }
    }

    private Categories resolveAndValidateParent(Categories category, Long parentCategoryId, CategoryType targetType) {
        if (parentCategoryId == null) {
            Categories existingParent = category.getParentCategory();
            if (existingParent != null && targetType != existingParent.getType()) {
                throw new CategoryTypeMismatchException(
                        String.format("Subcategory type (%s) must match parent category type (%s)", targetType, existingParent.getType())
                );
            }
            return existingParent;
        }

        if (parentCategoryId.equals(category.getId())) {
            throw new InvalidCategoryHierarchyException("Category cannot be its own parent");
        }

        boolean hasChildren = categoriesRepository.existsByParentCategoryIdAndDeletedAtIsNull(category.getId());
        if (hasChildren) {
            throw new InvalidCategoryHierarchyException("Category with subcategories cannot be converted into a subcategory");
        }

        Categories newParent = categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(parentCategoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Parent category not found with id: " + parentCategoryId));

        if (newParent.getType() != targetType) {
            throw new CategoryTypeMismatchException(
                    String.format("Subcategory type (%s) must match parent category type (%s)", targetType, newParent.getType())
            );
        }

        if (newParent.getParentCategory() != null) {
            throw new InvalidCategoryHierarchyException("Subcategories cannot have subcategories (maximum 2-level hierarchy allowed)");
        }

        return newParent;
    }

    private void checkDuplicateCategoryName(Categories category, Categories newParent, CategoryType targetType, String targetName, boolean parentChanged) {
        boolean nameChanged = !targetName.equalsIgnoreCase(category.getName());
        boolean typeChanged = targetType != category.getType();

        if (nameChanged || parentChanged || typeChanged) {
            boolean exists = (newParent != null)
                    ? categoriesRepository.existsByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(
                            newParent.getId(), targetType, targetName, category.getId())
                    : categoriesRepository.existsByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(
                            targetType, targetName, category.getId());

            if (exists) {
                throw new CategoryAlreadyExistsException("Category with name '" + targetName + "' already exists");
            }
        }
    }

    private void updateCategoryFields(Categories category, String targetName, CategoryType targetType, Categories newParent, UpdateCategoryRequest request) {
        if (request.getName() != null && !request.getName().isBlank()) {
            category.setName(targetName);
        }
        category.setType(targetType);
        category.setParentCategory(newParent);

        if (request.getIcon() != null) {
            category.setIcon(request.getIcon());
        }

        if (request.getColor() != null) {
            category.setColor(request.getColor());
        }
    }

    @Override
    @Transactional
    public void deleteDefaultCategory(Long id) {
        Categories category = categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(id)
                .orElseThrow(() -> new CategoryNotFoundException("Default category not found with id: " + id));

        LocalDateTime now = LocalDateTime.now();
        category.setDeletedAt(now);
        categoriesRepository.save(category);

        List<Categories> subcategories = categoriesRepository.findSubcategories(id);
        if (!subcategories.isEmpty()) {
            for (Categories sub : subcategories) {
                sub.setDeletedAt(now);
            }
            categoriesRepository.saveAll(subcategories);
        }
    }

    @Override
    @Transactional
    public void restoreDefaultCategory(Long id) {
        Categories category = categoriesRepository.findByIdAndIsDefaultTrue(id)
                .orElseThrow(() -> new CategoryNotFoundException("Default category not found with id: " + id));

        category.setDeletedAt(null);
        categoriesRepository.save(category);

        List<Categories> subcategories = categoriesRepository.findAllSubcategoriesByParentId(id);
        if (!subcategories.isEmpty()) {
            for (Categories sub : subcategories) {
                sub.setDeletedAt(null);
            }
            categoriesRepository.saveAll(subcategories);
        }
    }

    @Override
    @Transactional
    public int seedDefaultCategories(boolean override) {
        List<DefaultCategoriesSeedData.SeedItem> defaultCategories = DefaultCategoriesSeedData.getDefaultCategories();
        int count = 0;

        for (DefaultCategoriesSeedData.SeedItem rootItem : defaultCategories) {
            Categories rootCategory = categoriesRepository
                    .findByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(rootItem.type(), rootItem.name())
                    .orElse(null);

            if (rootCategory == null) {
                rootCategory = Categories.builder()
                        .user(null)
                        .parentCategory(null)
                        .name(rootItem.name())
                        .type(rootItem.type())
                        .icon(rootItem.icon())
                        .color(rootItem.color())
                        .isDefault(true)
                        .build();
                rootCategory = categoriesRepository.save(rootCategory);
                count++;
            } else if (override) {
                rootCategory.setIcon(rootItem.icon());
                rootCategory.setColor(rootItem.color());
                rootCategory.setDeletedAt(null);
                rootCategory = categoriesRepository.save(rootCategory);
                count++;
            }

            for (DefaultCategoriesSeedData.SeedItem subItem : rootItem.subcategories()) {
                Categories subCategory = categoriesRepository
                        .findByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(rootCategory.getId(), subItem.type(), subItem.name())
                        .orElse(null);

                if (subCategory == null) {
                    subCategory = Categories.builder()
                            .user(null)
                            .parentCategory(rootCategory)
                            .name(subItem.name())
                            .type(subItem.type())
                            .icon(subItem.icon())
                            .color(subItem.color())
                            .isDefault(true)
                            .build();
                    categoriesRepository.save(subCategory);
                    count++;
                } else if (override) {
                    subCategory.setIcon(subItem.icon());
                    subCategory.setColor(subItem.color());
                    subCategory.setDeletedAt(null);
                    categoriesRepository.save(subCategory);
                    count++;
                }
            }
        }

        return count;
    }
}
