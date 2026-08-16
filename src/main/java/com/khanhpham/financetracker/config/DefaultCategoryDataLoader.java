package com.khanhpham.financetracker.config;

import com.khanhpham.financetracker.repository.CategoriesRepository;
import com.khanhpham.financetracker.service.AdminCategoriesService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DefaultCategoryDataLoader implements ApplicationRunner {

    private final CategoriesRepository categoriesRepository;
    private final AdminCategoriesService adminCategoriesService;

    @Override
    public void run(ApplicationArguments args) {
        long count = categoriesRepository.countByIsDefaultTrueAndDeletedAtIsNull();
        if (count == 0) {
            log.info("No default categories found in database. Initializing default system categories...");
            int seededCount = adminCategoriesService.seedDefaultCategories(false);
            log.info("Default system categories initialized successfully. Seeded {} items.", seededCount);
        } else {
            log.debug("Default categories already present in database (count: {}). Skipping auto-seeding.", count);
        }
    }
}
