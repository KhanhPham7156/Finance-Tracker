package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.CategoryAlreadyExistsException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.exception.InvalidCategoryHierarchyException;
import com.khanhpham.financetracker.exception.InvalidCategoryOperationException;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.CategoriesService;
import com.khanhpham.financetracker.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CategoriesController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class CategoriesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoriesService categoriesService;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private RateLimiterService rateLimiterService;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        when(rateLimiterService.isEnabled()).thenReturn(false);
    }

    private CategoryResponse sampleRoot() {
        return CategoryResponse.builder()
                .id(10L)
                .userId(1L)
                .name("Food")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF5722")
                .isDefault(false)
                .build();
    }

    // ==================== GET /api/v1/categories ====================

    @Test
    @WithMockUser(username = "alice")
    void getCategories_defaultParams_returnsFlatList() throws Exception {
        when(categoriesService.getCategories("alice", null, false)).thenReturn(List.of(sampleRoot()));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].name").value("Food"))
                .andExpect(jsonPath("$[0].type").value("EXPENSE"));
    }

    @Test
    @WithMockUser(username = "alice")
    void getCategories_withTypeAndTreeTrue_returnsTree() throws Exception {
        CategoryResponse sub = CategoryResponse.builder()
                .id(11L)
                .userId(1L)
                .name("Coffee")
                .type(CategoryType.EXPENSE)
                .parentId(10L)
                .isDefault(false)
                .build();
        CategoryResponse root = sampleRoot();
        root.setSubcategories(List.of(sub));

        when(categoriesService.getCategories("alice", CategoryType.EXPENSE, true)).thenReturn(List.of(root));

        mockMvc.perform(get("/api/v1/categories")
                        .param("type", "EXPENSE")
                        .param("tree", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].subcategories[0].id").value(11))
                .andExpect(jsonPath("$[0].subcategories[0].name").value("Coffee"));
    }

    @Test
    @WithMockUser(username = "alice")
    void getCategories_invalidTypeParam_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/categories").param("type", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(categoriesService);
    }

    @Test
    void getCategories_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(categoriesService);
    }

    // ==================== POST /api/v1/categories ====================

    @Test
    @WithMockUser(username = "alice")
    void createCategory_whenValidRoot_returns201Created() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF5722")
                .build();

        when(categoriesService.createCategory(eq("alice"), any(CreateCategoryRequest.class)))
                .thenReturn(sampleRoot());

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Food"))
                .andExpect(jsonPath("$.type").value("EXPENSE"));
    }

    @Test
    @WithMockUser(username = "alice")
    void createCategory_whenValidationFails_returns400() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("")
                .type(null)
                .build();

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.type").exists());

        verifyNoInteractions(categoriesService);
    }

    @Test
    @WithMockUser(username = "alice")
    void createCategory_whenHierarchyInvalid_returns400() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Deep Sub")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(11L)
                .build();

        when(categoriesService.createCategory(eq("alice"), any(CreateCategoryRequest.class)))
                .thenThrow(new InvalidCategoryHierarchyException("Subcategories cannot have subcategories"));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "alice")
    void createCategory_whenTypeMismatch_returns400() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Sub")
                .type(CategoryType.INCOME)
                .parentCategoryId(10L)
                .build();

        when(categoriesService.createCategory(eq("alice"), any(CreateCategoryRequest.class)))
                .thenThrow(new CategoryTypeMismatchException("Subcategory type must match parent"));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "alice")
    void createCategory_whenDuplicateName_returns409() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food")
                .type(CategoryType.EXPENSE)
                .build();

        when(categoriesService.createCategory(eq("alice"), any(CreateCategoryRequest.class)))
                .thenThrow(new CategoryAlreadyExistsException("Category with name 'Food' already exists"));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // ==================== PATCH /api/v1/categories/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void updateCategory_whenValid_returns200() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("Dining").build();
        CategoryResponse updated = sampleRoot();
        updated.setName("Dining");

        when(categoriesService.updateCategory(eq("alice"), eq(10L), any(UpdateCategoryRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/v1/categories/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dining"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateCategory_whenNotFoundOrDefault_returns404() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("New").build();

        when(categoriesService.updateCategory(eq("alice"), eq(20L), any(UpdateCategoryRequest.class)))
                .thenThrow(new CategoryNotFoundException("Category not found with id: 20"));

        mockMvc.perform(patch("/api/v1/categories/20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==================== DELETE /api/v1/categories/{id} ====================

    @Test
    @WithMockUser(username = "alice")
    void deleteCategory_whenValid_returns204NoContent() throws Exception {
        doNothing().when(categoriesService).deleteCategory("alice", 10L);

        mockMvc.perform(delete("/api/v1/categories/10"))
                .andExpect(status().isNoContent());

        verify(categoriesService).deleteCategory("alice", 10L);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteCategory_whenDefaultCategory_returns400() throws Exception {
        doThrow(new InvalidCategoryOperationException("Default system categories cannot be deleted"))
                .when(categoriesService).deleteCategory("alice", 20L);

        mockMvc.perform(delete("/api/v1/categories/20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Default system categories cannot be deleted"));
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteCategory_whenNotFound_returns404() throws Exception {
        doThrow(new CategoryNotFoundException("Category not found with id: 999"))
                .when(categoriesService).deleteCategory("alice", 999L);

        mockMvc.perform(delete("/api/v1/categories/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteCategory_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/api/v1/categories/10"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(categoriesService);
    }
}
