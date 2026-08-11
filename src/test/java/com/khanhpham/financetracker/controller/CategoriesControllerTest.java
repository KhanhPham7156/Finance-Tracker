package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.CategoryAlreadyExistsException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.service.CategoriesService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CategoriesControllerTest {

    private MockMvc mockMvc;

    @Mock
    private CategoriesService categoriesService;

    @InjectMocks
    private CategoriesController categoriesController;

    private ObjectMapper objectMapper;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoriesController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        authentication = new UsernamePasswordAuthenticationToken("testuser", "password");
    }

    @Test
    @DisplayName("POST /api/v1/categories - Success returns 201 Created")
    void createCategory_success_returns201Created() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Entertainment")
                .type(CategoryType.EXPENSE)
                .parentCategoryId(10L)
                .icon("film")
                .color("#9C27B0")
                .build();

        CategoryResponse mockResponse = CategoryResponse.builder()
                .id(105L)
                .name("Entertainment")
                .type(CategoryType.EXPENSE)
                .parentId(10L)
                .icon("film")
                .color("#9C27B0")
                .isDefault(false)
                .build();

        when(categoriesService.createCategory(eq("testuser"), any(CreateCategoryRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/categories")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(105L))
                .andExpect(jsonPath("$.name").value("Entertainment"))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.parentId").value(10L))
                .andExpect(jsonPath("$.isDefault").value(false));
    }

    @Test
    @DisplayName("POST /api/v1/categories - Invalid request body returns 400 Bad Request")
    void createCategory_invalidRequest_returns400BadRequest() throws Exception {
        CreateCategoryRequest invalidRequest = CreateCategoryRequest.builder()
                .name("") // Blank name
                .type(null) // Null type
                .build();

        mockMvc.perform(post("/api/v1/categories")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/categories - Duplicate category name returns 409 Conflict")
    void createCategory_duplicateName_returns409Conflict() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Entertainment")
                .type(CategoryType.EXPENSE)
                .build();

        when(categoriesService.createCategory(eq("testuser"), any(CreateCategoryRequest.class)))
                .thenThrow(new CategoryAlreadyExistsException("Category with name 'Entertainment' already exists"));

        mockMvc.perform(post("/api/v1/categories")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Category with name 'Entertainment' already exists"));
    }

    @Test
    @DisplayName("POST /api/v1/categories - Category type mismatch returns 400 Bad Request")
    void createCategory_typeMismatch_returns400BadRequest() throws Exception {
        CreateCategoryRequest request = CreateCategoryRequest.builder()
                .name("Invalid Sub")
                .type(CategoryType.INCOME)
                .parentCategoryId(10L)
                .build();

        when(categoriesService.createCategory(eq("testuser"), any(CreateCategoryRequest.class)))
                .thenThrow(new CategoryTypeMismatchException("Subcategory type (INCOME) must match parent category type (EXPENSE)"));

        mockMvc.perform(post("/api/v1/categories")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Subcategory type (INCOME) must match parent category type (EXPENSE)"));
    }

    @Test
    @DisplayName("GET /api/v1/categories - Success returns 200 OK")
    void getCategories_success_returns200OK() throws Exception {
        CategoryResponse category = CategoryResponse.builder()
                .id(1L)
                .name("Food & Dining")
                .type(CategoryType.EXPENSE)
                .isDefault(true)
                .build();

        when(categoriesService.getCategories("testuser", null, false))
                .thenReturn(List.of(category));

        mockMvc.perform(get("/api/v1/categories")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Food & Dining"));
    }

    @Test
    @DisplayName("PATCH /api/v1/categories/{id} - Success returns 200 OK")
    void updateCategory_success_returns200OK() throws Exception {
        UpdateCategoryRequest request = UpdateCategoryRequest.builder()
                .name("Updated Shopping")
                .icon("shopping-cart")
                .color("#00FF00")
                .build();

        CategoryResponse mockResponse = CategoryResponse.builder()
                .id(100L)
                .name("Updated Shopping")
                .type(CategoryType.EXPENSE)
                .icon("shopping-cart")
                .color("#00FF00")
                .isDefault(false)
                .build();

        when(categoriesService.updateCategory(eq("testuser"), eq(100L), any(UpdateCategoryRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(patch("/api/v1/categories/100")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.name").value("Updated Shopping"))
                .andExpect(jsonPath("$.icon").value("shopping-cart"))
                .andExpect(jsonPath("$.color").value("#00FF00"));
    }

    @Test
    @DisplayName("PATCH /api/v1/categories/{id} - Invalid request body returns 400 Bad Request")
    void updateCategory_invalidRequest_returns400BadRequest() throws Exception {
        UpdateCategoryRequest invalidRequest = UpdateCategoryRequest.builder()
                .name("a".repeat(101))
                .build();

        mockMvc.perform(patch("/api/v1/categories/100")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }
}
