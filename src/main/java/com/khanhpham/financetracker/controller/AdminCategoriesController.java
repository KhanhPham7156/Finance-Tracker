package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.CreateCategoryRequest;
import com.khanhpham.financetracker.dto.request.UpdateCategoryRequest;
import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.service.AdminCategoriesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCategoriesController {

    private final AdminCategoriesService adminCategoriesService;

    @PostMapping
    public ResponseEntity<CategoryResponse> createDefaultCategory(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse category = adminCategoriesService.createDefaultCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(category);
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getDefaultCategories(
            @RequestParam(required = false) CategoryType type,
            @RequestParam(required = false, defaultValue = "false") Boolean tree,
            @RequestParam(required = false, defaultValue = "false") Boolean includeDeleted) {
        List<CategoryResponse> categories = adminCategoriesService.getDefaultCategories(type, tree, includeDeleted);
        return ResponseEntity.ok(categories);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CategoryResponse> updateDefaultCategory(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCategoryRequest request) {
        CategoryResponse category = adminCategoriesService.updateDefaultCategory(id, request);
        return ResponseEntity.ok(category);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDefaultCategory(@PathVariable Long id) {
        adminCategoriesService.deleteDefaultCategory(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<Void> restoreDefaultCategory(@PathVariable Long id) {
        adminCategoriesService.restoreDefaultCategory(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/seed")
    public ResponseEntity<Map<String, Object>> seedDefaultCategories(
            @RequestParam(required = false, defaultValue = "false") boolean override) {
        int seededCount = adminCategoriesService.seedDefaultCategories(override);
        return ResponseEntity.ok(Map.of(
                "message", "Default categories seeded successfully",
                "count", seededCount
        ));
    }
}
