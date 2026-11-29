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
import com.khanhpham.financetracker.util.DefaultCategoriesSeedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCategoriesServiceImplTest {

    @Mock
    private CategoriesRepository categoriesRepository;

    @InjectMocks
    private AdminCategoriesServiceImpl adminCategoriesService;

    private Categories defaultRoot;

    @BeforeEach
    void setUp() {
        defaultRoot = Categories.builder()
                .id(1L)
                .user(null)
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF5722")
                .isDefault(true)
                .build();
    }

    // ==================== createDefaultCategory ====================

    @Test
    void createDefaultCategory_root_savesWithIsDefaultTrueAndNullUser() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("  Housing  ")
                .type(CategoryType.EXPENSE)
                .icon("home")
                .color("#4CAF50")
                .build();

        when(categoriesRepository.existsByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                CategoryType.EXPENSE, "Housing")).thenReturn(false);
        when(categoriesRepository.save(any(Categories.class))).thenAnswer(inv -> {
            Categories c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CategoryResponse response = adminCategoriesService.createDefaultCategory(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getUserId()).isNull();
        assertThat(response.getName()).isEqualTo("Housing");
        assertThat(response.getIsDefault()).isTrue();
    }

    @Test
    void createDefaultCategory_subcategory_savesUnderDefaultParent() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Groceries")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(1L)
                .build();

        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));
        when(categoriesRepository.existsByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                1L, CategoryType.EXPENSE, "Groceries")).thenReturn(false);
        when(categoriesRepository.save(any(Categories.class))).thenAnswer(inv -> {
            Categories c = inv.getArgument(0);
            c.setId(11L);
            return c;
        });

        CategoryResponse response = adminCategoriesService.createDefaultCategory(request);

        assertThat(response.getId()).isEqualTo(11L);
        assertThat(response.getParentId()).isEqualTo(1L);
        assertThat(response.getIsDefault()).isTrue();
    }

    @Test
    void createDefaultCategory_whenDuplicateRootName_throwsCategoryAlreadyExistsException() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .build();

        when(categoriesRepository.existsByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                CategoryType.EXPENSE, "Food & Dining")).thenReturn(true);

        assertThatThrownBy(() -> adminCategoriesService.createDefaultCategory(request))
                .isInstanceOf(CategoryAlreadyExistsException.class);
        verify(categoriesRepository, never()).save(any());
    }

    @Test
    void createDefaultCategory_whenParentTypeMismatch_throwsCategoryTypeMismatchException() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Salary")
                .type(CategoryType.INCOME)
                .parentCategoryId(1L)
                .build();

        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));

        assertThatThrownBy(() -> adminCategoriesService.createDefaultCategory(request))
                .isInstanceOf(CategoryTypeMismatchException.class);
        verify(categoriesRepository, never()).save(any());
    }

    @Test
    void createDefaultCategory_whenParentIsSubcategory_throwsInvalidCategoryHierarchyException() {
        Categories sub = Categories.builder()
                .id(2L)
                .parentCategory(defaultRoot)
                .name("Coffee")
                .type(CategoryType.EXPENSE)
                .isDefault(true)
                .build();

        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Latte")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(2L)
                .build();

        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(2L)).thenReturn(Optional.of(sub));

        assertThatThrownBy(() -> adminCategoriesService.createDefaultCategory(request))
                .isInstanceOf(InvalidCategoryHierarchyException.class);
        verify(categoriesRepository, never()).save(any());
    }

    // ==================== getDefaultCategories ====================

    @Test
    void getDefaultCategories_excludeDeletedNoTypeFlat_callsActiveQuery() {
        when(categoriesRepository.findByIsDefaultTrueAndDeletedAtIsNull()).thenReturn(List.of(defaultRoot));

        List<CategoryResponse> result = adminCategoriesService.getDefaultCategories(null, false, false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Food & Dining");
    }

    @Test
    void getDefaultCategories_includeDeletedWithTypeAndTree_buildsTree() {
        Categories sub = Categories.builder()
                .id(2L)
                .parentCategory(defaultRoot)
                .name("Coffee")
                .type(CategoryType.EXPENSE)
                .isDefault(true)
                .build();

        when(categoriesRepository.findByIsDefaultTrueAndType(CategoryType.EXPENSE))
                .thenReturn(List.of(defaultRoot, sub));

        List<CategoryResponse> tree = adminCategoriesService.getDefaultCategories(CategoryType.EXPENSE, true, true);

        assertThat(tree).hasSize(1);
        assertThat(tree.get(0).getSubcategories()).hasSize(1);
        assertThat(tree.get(0).getSubcategories().get(0).getName()).isEqualTo("Coffee");
    }

    // ==================== updateDefaultCategory ====================

    @Test
    void updateDefaultCategory_whenValid_updatesAndSaves() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .name("Food")
                .icon("bowl")
                .color("#111111")
                .build();

        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));
        when(categoriesRepository.existsByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(
                CategoryType.EXPENSE, "Food", 1L)).thenReturn(false);
        when(categoriesRepository.save(any(Categories.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse response = adminCategoriesService.updateDefaultCategory(1L, request);

        assertThat(response.getName()).isEqualTo("Food");
        assertThat(response.getIcon()).isEqualTo("bowl");
        assertThat(response.getColor()).isEqualTo("#111111");
    }

    @Test
    void updateDefaultCategory_whenNotFound_throwsCategoryNotFoundException() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("Food").build();
        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCategoriesService.updateDefaultCategory(99L, request))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void updateDefaultCategory_whenSelfAsParent_throwsInvalidCategoryHierarchyException() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().parentCategoryId(1L).build();
        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));

        assertThatThrownBy(() -> adminCategoriesService.updateDefaultCategory(1L, request))
                .isInstanceOf(InvalidCategoryHierarchyException.class);
    }

    @Test
    void updateDefaultCategory_whenHasChildrenAndChangingType_throwsCategoryTypeMismatchException() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().type(CategoryType.INCOME).build();
        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));
        when(categoriesRepository.existsByParentCategoryIdAndDeletedAtIsNull(1L)).thenReturn(true);

        assertThatThrownBy(() -> adminCategoriesService.updateDefaultCategory(1L, request))
                .isInstanceOf(CategoryTypeMismatchException.class);
    }

    // ==================== deleteDefaultCategory ====================

    @Test
    void deleteDefaultCategory_whenHasSubcategories_cascadesSoftDelete() {
        Categories sub = Categories.builder().id(2L).parentCategory(defaultRoot).name("Coffee").isDefault(true).build();
        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(1L)).thenReturn(Optional.of(defaultRoot));
        when(categoriesRepository.findSubcategories(1L)).thenReturn(List.of(sub));

        adminCategoriesService.deleteDefaultCategory(1L);

        assertThat(defaultRoot.getDeletedAt()).isNotNull();
        assertThat(sub.getDeletedAt()).isEqualTo(defaultRoot.getDeletedAt());
        verify(categoriesRepository).save(defaultRoot);
        verify(categoriesRepository).saveAll(List.of(sub));
    }

    @Test
    void deleteDefaultCategory_whenNotFound_throwsCategoryNotFoundException() {
        when(categoriesRepository.findByIdAndIsDefaultTrueAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCategoriesService.deleteDefaultCategory(99L))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    // ==================== restoreDefaultCategory ====================

    @Test
    void restoreDefaultCategory_whenHasDeletedSubcategories_cascadesRestore() {
        LocalDateTime deletedAt = LocalDateTime.now().minusDays(2);
        defaultRoot.setDeletedAt(deletedAt);
        Categories sub = Categories.builder()
                .id(2L)
                .parentCategory(defaultRoot)
                .name("Coffee")
                .isDefault(true)
                .deletedAt(deletedAt)
                .build();

        when(categoriesRepository.findByIdAndIsDefaultTrue(1L)).thenReturn(Optional.of(defaultRoot));
        when(categoriesRepository.findAllSubcategoriesByParentId(1L)).thenReturn(List.of(sub));

        adminCategoriesService.restoreDefaultCategory(1L);

        assertThat(defaultRoot.getDeletedAt()).isNull();
        assertThat(sub.getDeletedAt()).isNull();
        verify(categoriesRepository).save(defaultRoot);
        verify(categoriesRepository).saveAll(List.of(sub));
    }

    @Test
    void restoreDefaultCategory_whenNotFound_throwsCategoryNotFoundException() {
        when(categoriesRepository.findByIdAndIsDefaultTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCategoriesService.restoreDefaultCategory(99L))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    // ==================== seedDefaultCategories ====================

    @Test
    void seedDefaultCategories_whenEmptyAndOverrideFalse_insertsAllDefaultItems() {
        int expectedTotal = DefaultCategoriesSeedData.getDefaultCategories().stream()
                .mapToInt(item -> 1 + item.subcategories().size())
                .sum();

        AtomicLong idGen = new AtomicLong(1);
        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any())).thenReturn(Optional.empty());
        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any(), any())).thenReturn(Optional.empty());
        when(categoriesRepository.save(any(Categories.class))).thenAnswer(inv -> {
            Categories c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(idGen.getAndIncrement());
            }
            return c;
        });

        int seeded = adminCategoriesService.seedDefaultCategories(false);

        assertThat(seeded).isEqualTo(expectedTotal);
    }

    @Test
    void seedDefaultCategories_whenAllExistAndOverrideFalse_returnsZeroAndDoesNotSave() {
        Categories existingRoot = Categories.builder().id(1L).name("Existing Root").isDefault(true).build();
        Categories existingSub = Categories.builder().id(2L).parentCategory(existingRoot).name("Existing Sub").isDefault(true).build();

        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any())).thenReturn(Optional.of(existingRoot));
        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any(), any())).thenReturn(Optional.of(existingSub));

        int seeded = adminCategoriesService.seedDefaultCategories(false);

        assertThat(seeded).isZero();
        verify(categoriesRepository, never()).save(any());
    }

    @Test
    void seedDefaultCategories_whenAllExistAndOverrideTrue_updatesAllAndReturnsTotalCount() {
        int expectedTotal = DefaultCategoriesSeedData.getDefaultCategories().stream()
                .mapToInt(item -> 1 + item.subcategories().size())
                .sum();

        Categories existingRoot = Categories.builder().id(1L).name("Existing Root").isDefault(true).build();
        Categories existingSub = Categories.builder().id(2L).parentCategory(existingRoot).name("Existing Sub").isDefault(true).build();

        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any())).thenReturn(Optional.of(existingRoot));
        when(categoriesRepository.findByIsDefaultTrueAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(
                any(), any(), any())).thenReturn(Optional.of(existingSub));
        when(categoriesRepository.save(any(Categories.class))).thenAnswer(inv -> inv.getArgument(0));

        int seeded = adminCategoriesService.seedDefaultCategories(true);

        assertThat(seeded).isEqualTo(expectedTotal);
    }
}
