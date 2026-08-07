package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.CategoryResponse;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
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
