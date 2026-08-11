package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.*;
import com.khanhpham.financetracker.model.Categories;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.impl.CategoriesServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriesServiceImplTest {

    @Mock
    private CategoriesRepository categoriesRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private CategoriesServiceImpl categoriesService;

    private Users testUser;
    private Users otherUser;
    private Categories parentCategory;
    private Categories defaultParentCategory;

    @BeforeEach
    void setUp() {
        testUser = Users.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .build();

        otherUser = Users.builder()
                .id(2L)
                .username("otheruser")
                .email("other@example.com")
                .build();

        parentCategory = Categories.builder()
                .id(10L)
                .user(testUser)
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        defaultParentCategory = Categories.builder()
                .id(20L)
                .user(null)
                .name("Salary")
                .type(CategoryType.INCOME)
                .isDefault(true)
                .build();
    }

    @Test
    @DisplayName("Create root custom category successfully")
    void createCategory_success_rootCategory() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .icon("shopping-bag")
                .color("#FF5733")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.existsByUserIdAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(1L, CategoryType.EXPENSE, "Shopping"))
                .thenReturn(false);

        Categories savedCategory = Categories.builder()
                .id(100L)
                .user(testUser)
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .icon("shopping-bag")
                .color("#FF5733")
                .isDefault(false)
                .build();

        when(categoriesRepository.save(any(Categories.class))).thenReturn(savedCategory);

        CategoryResponse response = categoriesService.createCategory("testuser", request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getName()).isEqualTo("Shopping");
        assertThat(response.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(response.getIsDefault()).isFalse();
        assertThat(response.getParentId()).isNull();

        verify(categoriesRepository).save(any(Categories.class));
    }

    @Test
    @DisplayName("Create subcategory successfully under user-owned parent category")
    void createCategory_success_subCategory() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Restaurants")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(10L)
                .icon("utensils")
                .color("#33FF57")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L))
                .thenReturn(Optional.of(parentCategory));
        when(categoriesRepository.existsByUserIdAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(1L, 10L, CategoryType.EXPENSE, "Restaurants"))
                .thenReturn(false);

        Categories savedSubcategory = Categories.builder()
                .id(101L)
                .user(testUser)
                .parentCategory(parentCategory)
                .name("Restaurants")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#33FF57")
                .isDefault(false)
                .build();

        when(categoriesRepository.save(any(Categories.class))).thenReturn(savedSubcategory);

        CategoryResponse response = categoriesService.createCategory("testuser", request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getName()).isEqualTo("Restaurants");
        assertThat(response.getParentId()).isEqualTo(10L);
        assertThat(response.getIsDefault()).isFalse();
    }

    @Test
    @DisplayName("Create subcategory successfully under system default parent category")
    void createCategory_success_subCategoryUnderDefaultParent() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Bonus")
                .type(CategoryType.INCOME)
                .parentCategoryId(20L)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(20L))
                .thenReturn(Optional.of(defaultParentCategory));
        when(categoriesRepository.existsByUserIdAndParentCategoryIdAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(1L, 20L, CategoryType.INCOME, "Bonus"))
                .thenReturn(false);

        Categories savedSubcategory = Categories.builder()
                .id(102L)
                .user(testUser)
                .parentCategory(defaultParentCategory)
                .name("Bonus")
                .type(CategoryType.INCOME)
                .isDefault(false)
                .build();

        when(categoriesRepository.save(any(Categories.class))).thenReturn(savedSubcategory);

        CategoryResponse response = categoriesService.createCategory("testuser", request);

        assertThat(response).isNotNull();
        assertThat(response.getParentId()).isEqualTo(20L);
    }

    @Test
    @DisplayName("Throw CategoryNotFoundException when parent category does not exist")
    void createCategory_throwsCategoryNotFound_whenParentNotFound() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Sub")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(999L)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriesService.createCategory("testuser", request))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("Parent category not found with id: 999");

        verify(categoriesRepository, never()).save(any());
    }

    @Test
    @DisplayName("Throw CategoryNotFoundException when parent category belongs to another user")
    void createCategory_throwsCategoryNotFound_whenParentBelongsToOtherUser() {
        Categories otherUserParent = Categories.builder()
                .id(30L)
                .user(otherUser)
                .name("Other Category")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Sub")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(30L)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(30L))
                .thenReturn(Optional.of(otherUserParent));

        assertThatThrownBy(() -> categoriesService.createCategory("testuser", request))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("Parent category not found with id: 30");

        verify(categoriesRepository, never()).save(any());
    }

    @Test
    @DisplayName("Throw CategoryTypeMismatchException when subcategory type differs from parent type")
    void createCategory_throwsCategoryTypeMismatch_whenParentTypeMismatches() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Invalid Sub")
                .type(CategoryType.INCOME) // Parent is EXPENSE
                .parentCategoryId(10L)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(10L))
                .thenReturn(Optional.of(parentCategory));

        assertThatThrownBy(() -> categoriesService.createCategory("testuser", request))
                .isInstanceOf(CategoryTypeMismatchException.class)
                .hasMessageContaining("Subcategory type (INCOME) must match parent category type (EXPENSE)");

        verify(categoriesRepository, never()).save(any());
    }

    @Test
    @DisplayName("Throw InvalidCategoryHierarchyException when parent category is already a subcategory")
    void createCategory_throwsInvalidCategoryHierarchy_whenParentIsSubcategory() {
        Categories grandParent = Categories.builder().id(5L).build();
        Categories subCategoryAsParent = Categories.builder()
                .id(15L)
                .user(testUser)
                .parentCategory(grandParent) // Already a subcategory!
                .name("Subcategory Parent")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Deep Subcategory")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(15L)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndDeletedAtIsNull(15L))
                .thenReturn(Optional.of(subCategoryAsParent));

        assertThatThrownBy(() -> categoriesService.createCategory("testuser", request))
                .isInstanceOf(InvalidCategoryHierarchyException.class)
                .hasMessageContaining("Subcategories cannot have subcategories");

        verify(categoriesRepository, never()).save(any());
    }

    @Test
    @DisplayName("Throw CategoryAlreadyExistsException when duplicate root category name exists")
    void createCategory_throwsCategoryAlreadyExists_whenDuplicateRootCategoryName() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.existsByUserIdAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndDeletedAtIsNull(1L, CategoryType.EXPENSE, "Shopping"))
                .thenReturn(true);

        assertThatThrownBy(() -> categoriesService.createCategory("testuser", request))
                .isInstanceOf(CategoryAlreadyExistsException.class)
                .hasMessageContaining("Category with name 'Shopping' already exists");

        verify(categoriesRepository, never()).save(any());
    }

    @Test
    @DisplayName("Throw UsernameNotFoundException when user is not found")
    void createCategory_throwsUsernameNotFound_whenUserNotFound() {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("unknown"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriesService.createCategory("unknown", request))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    @DisplayName("Update category successfully")
    void updateCategory_success_updateFields() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .name("Updated Shopping")
                .icon("shopping-cart")
                .color("#00FF00")
                .build();

        Categories existingCategory = Categories.builder()
                .id(100L)
                .user(testUser)
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .icon("shopping-bag")
                .color("#FF5733")
                .isDefault(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingCategory));
        when(categoriesRepository.existsByUserIdAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(1L, CategoryType.EXPENSE, "Updated Shopping", 100L))
                .thenReturn(false);
        when(categoriesRepository.save(any(Categories.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryResponse response = categoriesService.updateCategory("testuser", 100L, request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getName()).isEqualTo("Updated Shopping");
        assertThat(response.getIcon()).isEqualTo("shopping-cart");
        assertThat(response.getColor()).isEqualTo("#00FF00");

        verify(categoriesRepository).save(existingCategory);
    }

    @Test
    @DisplayName("Throw CategoryNotFoundException when category to update is not found or is default")
    void updateCategory_throwsCategoryNotFound_whenNotFoundOrDefault() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .name("New Name")
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndUserIdAndDeletedAtIsNull(999L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriesService.updateCategory("testuser", 999L, request))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("Category not found with id: 999");
    }

    @Test
    @DisplayName("Throw CategoryAlreadyExistsException when update name conflicts with existing category")
    void updateCategory_throwsCategoryAlreadyExists_whenDuplicateName() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .name("Food & Dining")
                .build();

        Categories existingCategory = Categories.builder()
                .id(100L)
                .user(testUser)
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingCategory));
        when(categoriesRepository.existsByUserIdAndParentCategoryIsNullAndTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(1L, CategoryType.EXPENSE, "Food & Dining", 100L))
                .thenReturn(true);

        assertThatThrownBy(() -> categoriesService.updateCategory("testuser", 100L, request))
                .isInstanceOf(CategoryAlreadyExistsException.class)
                .hasMessageContaining("Category with name 'Food & Dining' already exists");
    }

    @Test
    @DisplayName("Throw InvalidCategoryHierarchyException when category sets itself as parent")
    void updateCategory_throwsInvalidCategoryHierarchy_whenSelfParenting() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .parentCategoryId(100L)
                .build();

        Categories existingCategory = Categories.builder()
                .id(100L)
                .user(testUser)
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingCategory));

        assertThatThrownBy(() -> categoriesService.updateCategory("testuser", 100L, request))
                .isInstanceOf(InvalidCategoryHierarchyException.class)
                .hasMessageContaining("Category cannot be its own parent");
    }

    @Test
    @DisplayName("Throw InvalidCategoryHierarchyException when category with subcategories attempts to become a subcategory")
    void updateCategory_throwsInvalidCategoryHierarchy_whenCategoryHasChildrenAndBecomesSubcategory() {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .parentCategoryId(10L)
                .build();

        Categories existingCategory = Categories.builder()
                .id(100L)
                .user(testUser)
                .name("Shopping")
                .type(CategoryType.EXPENSE)
                .isDefault(false)
                .build();

        when(usersRepository.findByUsernameAndDeletedAtIsNull("testuser"))
                .thenReturn(Optional.of(testUser));
        when(categoriesRepository.findByIdAndUserIdAndDeletedAtIsNull(100L, 1L))
                .thenReturn(Optional.of(existingCategory));
        when(categoriesRepository.existsByParentCategoryIdAndDeletedAtIsNull(100L))
                .thenReturn(true);

        assertThatThrownBy(() -> categoriesService.updateCategory("testuser", 100L, request))
                .isInstanceOf(InvalidCategoryHierarchyException.class)
                .hasMessageContaining("Category with subcategories cannot be converted into a subcategory");
    }
}
