package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.service.CategoriesService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoriesController {

    private final CategoriesService categoriesService;

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getCategories(
            Authentication authentication,
            @RequestParam(required = false) CategoryType type,
            @RequestParam(required = false, defaultValue = "false") Boolean tree) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        List<CategoryResponse> categories = categoriesService.getCategories(username, type, tree);
        return ResponseEntity.ok(categories);
    }
}
