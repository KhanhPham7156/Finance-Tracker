package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.CategoryAlreadyExistsException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.exception.InvalidCategoryHierarchyException;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.AdminCategoriesService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminCategoriesController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class AdminCategoriesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminCategoriesService adminCategoriesService;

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

    private CategoryResponse sampleDefaultCategory() {
        return CategoryResponse.builder()
                .id(1L)
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF5722")
                .isDefault(true)
                .build();
    }

    // ==================== POST /api/v1/admin/categories ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createDefaultCategory_asAdminValid_returns201Created() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF5722")
                .build();

        when(adminCategoriesService.createDefaultCategory(any(CreateCategoryRequest.class)))
                .thenReturn(sampleDefaultCategory());

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Food & Dining"))
                .andExpect(jsonPath("$.isDefault").value(true));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createDefaultCategory_whenValidationFails_returns400() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("")
                .type(null)
                .build();

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.type").exists());

        verifyNoInteractions(adminCategoriesService);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createDefaultCategory_whenDuplicate_returns409() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .build();

        when(adminCategoriesService.createDefaultCategory(any(CreateCategoryRequest.class)))
                .thenThrow(new CategoryAlreadyExistsException("Category with name 'Food & Dining' already exists"));

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createDefaultCategory_whenInvalidHierarchy_returns400() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Deep Sub")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(2L)
                .build();

        when(adminCategoriesService.createDefaultCategory(any(CreateCategoryRequest.class)))
                .thenThrow(new InvalidCategoryHierarchyException("Maximum 2-level hierarchy allowed"));

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void createDefaultCategory_asRegularUser_returns403() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food")
                .type(CategoryType.EXPENSE)
                .build();

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(adminCategoriesService);
    }

    @Test
    void createDefaultCategory_unauthenticated_returns401() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Food")
                .type(CategoryType.EXPENSE)
                .build();

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminCategoriesService);
    }

    // ==================== GET /api/v1/admin/categories ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void getDefaultCategories_asAdminWithParams_returns200() throws Exception {
        when(adminCategoriesService.getDefaultCategories(CategoryType.EXPENSE, true, true))
                .thenReturn(List.of(sampleDefaultCategory()));

        mockMvc.perform(get("/api/v1/admin/categories")
                        .param("type", "EXPENSE")
                        .param("tree", "true")
                        .param("includeDeleted", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Food & Dining"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getDefaultCategories_asRegularUser_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminCategoriesService);
    }

    // ==================== PATCH /api/v1/admin/categories/{id} ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void updateDefaultCategory_asAdminValid_returns200() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("Food Updated").build();
        CategoryResponse updated = sampleDefaultCategory();
        updated.setName("Food Updated");

        when(adminCategoriesService.updateDefaultCategory(eq(1L), any(UpdateCategoryRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/v1/admin/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Food Updated"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void updateDefaultCategory_whenNotFound_returns404() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("Food").build();

        when(adminCategoriesService.updateDefaultCategory(eq(99L), any(UpdateCategoryRequest.class)))
                .thenThrow(new CategoryNotFoundException("Default category not found with id: 99"));

        mockMvc.perform(patch("/api/v1/admin/categories/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void updateDefaultCategory_asRegularUser_returns403() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder().name("Food").build();

        mockMvc.perform(patch("/api/v1/admin/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminCategoriesService);
    }

    // ==================== DELETE /api/v1/admin/categories/{id} ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteDefaultCategory_asAdmin_returns204NoContent() throws Exception {
        doNothing().when(adminCategoriesService).deleteDefaultCategory(1L);

        mockMvc.perform(delete("/api/v1/admin/categories/1"))
                .andExpect(status().isNoContent());

        verify(adminCategoriesService).deleteDefaultCategory(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteDefaultCategory_whenNotFound_returns404() throws Exception {
        doThrow(new CategoryNotFoundException("Default category not found with id: 99"))
                .when(adminCategoriesService).deleteDefaultCategory(99L);

        mockMvc.perform(delete("/api/v1/admin/categories/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void deleteDefaultCategory_asRegularUser_returns403() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/categories/1"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminCategoriesService);
    }

    // ==================== PUT /api/v1/admin/categories/{id}/restore ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreDefaultCategory_asAdmin_returns200() throws Exception {
        doNothing().when(adminCategoriesService).restoreDefaultCategory(1L);

        mockMvc.perform(put("/api/v1/admin/categories/1/restore"))
                .andExpect(status().isOk());

        verify(adminCategoriesService).restoreDefaultCategory(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void restoreDefaultCategory_whenNotFound_returns404() throws Exception {
        doThrow(new CategoryNotFoundException("Default category not found with id: 99"))
                .when(adminCategoriesService).restoreDefaultCategory(99L);

        mockMvc.perform(put("/api/v1/admin/categories/99/restore"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void restoreDefaultCategory_asRegularUser_returns403() throws Exception {
        mockMvc.perform(put("/api/v1/admin/categories/1/restore"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminCategoriesService);
    }

    // ==================== POST /api/v1/admin/categories/seed ====================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void seedDefaultCategories_defaultOverrideFalse_returns200WithCount() throws Exception {
        when(adminCategoriesService.seedDefaultCategories(false)).thenReturn(25);

        mockMvc.perform(post("/api/v1/admin/categories/seed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Default categories seeded successfully"))
                .andExpect(jsonPath("$.count").value(25));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void seedDefaultCategories_withOverrideTrue_returns200WithCount() throws Exception {
        when(adminCategoriesService.seedDefaultCategories(true)).thenReturn(30);

        mockMvc.perform(post("/api/v1/admin/categories/seed").param("override", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(30));

        verify(adminCategoriesService).seedDefaultCategories(true);
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void seedDefaultCategories_asRegularUser_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories/seed"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminCategoriesService);
    }
}
