package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.service.BudgetsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = BudgetsController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class, RateLimitingFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class BudgetsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BudgetsService budgetsService;

    @Test
    void getActiveBudgets_returnsOkWithBudgetList() throws Exception {
        BudgetResponse budget = BudgetResponse.builder()
                .id(1L)
                .userId(10L)
                .categoryId(5L)
                .categoryName("Food")
                .name("Monthly Food")
                .limitAmount(new BigDecimal("1000.00"))
                .spentAmount(new BigDecimal("250.00"))
                .remainingAmount(new BigDecimal("750.00"))
                .spentPercentage(new BigDecimal("25.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(5L)
                .isActive(true)
                .build();

        when(budgetsService.getActiveBudgets("khanhpham")).thenReturn(List.of(budget));

        mockMvc.perform(get("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Monthly Food"))
                .andExpect(jsonPath("$[0].limitAmount").value(1000.00))
                .andExpect(jsonPath("$[0].spentAmount").value(250.00))
                .andExpect(jsonPath("$[0].remainingAmount").value(750.00))
                .andExpect(jsonPath("$[0].spentPercentage").value(25.00))
                .andExpect(jsonPath("$[0].period").value("MONTHLY"))
                .andExpect(jsonPath("$[0].currentPeriodStart").value("2026-11-01"))
                .andExpect(jsonPath("$[0].currentPeriodEnd").value("2026-11-30"))
                .andExpect(jsonPath("$[0].daysRemaining").value(5));
    }
}
