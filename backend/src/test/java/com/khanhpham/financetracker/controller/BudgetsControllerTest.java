package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.CreateBudgetRequest;
import com.khanhpham.financetracker.dto.request.UpdateBudgetRequest;
import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.exception.BudgetAlreadyExistsException;
import com.khanhpham.financetracker.exception.BudgetNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.CategoryTypeMismatchException;
import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.enums.BudgetAlertLevel;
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
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void createBudget_validRequest_returnsCreatedWithBudgetResponse() throws Exception {
        BudgetResponse created = BudgetResponse.builder()
                .id(10L)
                .userId(1L)
                .categoryId(5L)
                .categoryName("Food")
                .name("Monthly Food")
                .limitAmount(new BigDecimal("3000000.00"))
                .spentAmount(BigDecimal.ZERO)
                .remainingAmount(new BigDecimal("3000000.00"))
                .spentPercentage(new BigDecimal("0.00"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(3L)
                .isActive(true)
                .build();

        when(budgetsService.createBudget(eq("khanhpham"), any(CreateBudgetRequest.class))).thenReturn(created);

        String body = """
                {
                  "categoryId": 5,
                  "name": "Monthly Food",
                  "limitAmount": 3000000.00,
                  "currencyCode": "VND",
                  "period": "MONTHLY",
                  "startDate": "2026-11-01",
                  "endDate": "2026-11-30"
                }
                """;

        mockMvc.perform(post("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Monthly Food"))
                .andExpect(jsonPath("$.limitAmount").value(3000000.00))
                .andExpect(jsonPath("$.period").value("MONTHLY"))
                .andExpect(jsonPath("$.isActive").value(true));
    }

    @Test
    void createBudget_invalidRequestBody_returnsBadRequest() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "limitAmount": 0,
                  "period": null
                }
                """;

        mockMvc.perform(post("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.limitAmount").exists())
                .andExpect(jsonPath("$.details.period").exists());
    }

    @Test
    void createBudget_overlappingBudget_returnsConflict() throws Exception {
        when(budgetsService.createBudget(eq("khanhpham"), any(CreateBudgetRequest.class)))
                .thenThrow(new BudgetAlreadyExistsException("An active budget already exists for this category and period"));

        String body = """
                {
                  "categoryId": 5,
                  "name": "Duplicate Food",
                  "limitAmount": 1000.00,
                  "period": "MONTHLY"
                }
                """;

        mockMvc.perform(post("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createBudget_incomeCategory_returnsBadRequest() throws Exception {
        when(budgetsService.createBudget(eq("khanhpham"), any(CreateBudgetRequest.class)))
                .thenThrow(new CategoryTypeMismatchException("Budgets can only be created for EXPENSE categories"));

        String body = """
                {
                  "categoryId": 30,
                  "name": "Salary Budget",
                  "limitAmount": 1000.00,
                  "period": "MONTHLY"
                }
                """;

        mockMvc.perform(post("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createBudget_missingCategory_returnsNotFound() throws Exception {
        when(budgetsService.createBudget(eq("khanhpham"), any(CreateBudgetRequest.class)))
                .thenThrow(new CategoryNotFoundException("Category not found with id: 999"));

        String body = """
                {
                  "categoryId": 999,
                  "name": "Missing Category",
                  "limitAmount": 1000.00,
                  "period": "DAILY"
                }
                """;

        mockMvc.perform(post("/api/v1/budgets")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getBudgetProgress_existingBudget_returnsOkWithProgressResponse() throws Exception {
        BudgetProgressResponse progress = BudgetProgressResponse.builder()
                .budgetId(10L)
                .name("Monthly Food")
                .categoryId(5L)
                .categoryName("Food")
                .period(BudgetPeriod.MONTHLY)
                .currencyCode("VND")
                .limitAmount(new BigDecimal("1000.00"))
                .spentAmount(new BigDecimal("250.00"))
                .remainingAmount(new BigDecimal("750.00"))
                .spentPercentage(new BigDecimal("25.00"))
                .isOverBudget(false)
                .isActive(true)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(5L)
                .build();

        when(budgetsService.getBudgetProgress("khanhpham", 10L)).thenReturn(progress);

        mockMvc.perform(get("/api/v1/budgets/10/progress")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.budgetId").value(10))
                .andExpect(jsonPath("$.name").value("Monthly Food"))
                .andExpect(jsonPath("$.categoryId").value(5))
                .andExpect(jsonPath("$.categoryName").value("Food"))
                .andExpect(jsonPath("$.period").value("MONTHLY"))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.limitAmount").value(1000.00))
                .andExpect(jsonPath("$.spentAmount").value(250.00))
                .andExpect(jsonPath("$.remainingAmount").value(750.00))
                .andExpect(jsonPath("$.spentPercentage").value(25.00))
                .andExpect(jsonPath("$.isOverBudget").value(false))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.currentPeriodStart").value("2026-11-01"))
                .andExpect(jsonPath("$.currentPeriodEnd").value("2026-11-30"))
                .andExpect(jsonPath("$.daysRemaining").value(5));
    }

    @Test
    void getBudgetProgress_notFoundBudget_returnsNotFound() throws Exception {
        when(budgetsService.getBudgetProgress("khanhpham", 999L))
                .thenThrow(new BudgetNotFoundException("Budget not found with id: 999"));

        mockMvc.perform(get("/api/v1/budgets/999/progress")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Budget not found with id: 999"));
    }

    @Test
    void getBudgetProgress_invalidBudgetId_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/budgets/abc/progress")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateBudget_validRequest_returnsOkWithUpdatedBudget() throws Exception {
        BudgetResponse updated = BudgetResponse.builder()
                .id(10L)
                .userId(1L)
                .categoryId(5L)
                .categoryName("Food")
                .name("Updated Food")
                .limitAmount(new BigDecimal("4500000.00"))
                .spentAmount(new BigDecimal("500000.00"))
                .remainingAmount(new BigDecimal("4000000.00"))
                .spentPercentage(new BigDecimal("11.11"))
                .currencyCode("VND")
                .period(BudgetPeriod.MONTHLY)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 30))
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(3L)
                .isActive(true)
                .build();

        when(budgetsService.updateBudget(eq("khanhpham"), eq(10L), any(UpdateBudgetRequest.class)))
                .thenReturn(updated);

        String body = """
                {
                  "categoryId": 5,
                  "name": "Updated Food",
                  "limitAmount": 4500000.00,
                  "currencyCode": "VND",
                  "period": "MONTHLY",
                  "startDate": "2026-11-01",
                  "endDate": "2026-11-30",
                  "isActive": true
                }
                """;

        mockMvc.perform(put("/api/v1/budgets/10")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Updated Food"))
                .andExpect(jsonPath("$.limitAmount").value(4500000.00))
                .andExpect(jsonPath("$.spentPercentage").value(11.11));
    }

    @Test
    void updateBudget_invalidRequestBody_returnsBadRequest() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "limitAmount": 0,
                  "period": null
                }
                """;

        mockMvc.perform(put("/api/v1/budgets/10")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.limitAmount").exists())
                .andExpect(jsonPath("$.details.period").exists());
    }

    @Test
    void updateBudget_notFoundBudget_returnsNotFound() throws Exception {
        when(budgetsService.updateBudget(eq("khanhpham"), eq(999L), any(UpdateBudgetRequest.class)))
                .thenThrow(new BudgetNotFoundException("Budget not found with id: 999"));

        String body = """
                {
                  "name": "Updated Food",
                  "limitAmount": 1000.00,
                  "period": "MONTHLY"
                }
                """;

        mockMvc.perform(put("/api/v1/budgets/999")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateBudget_overlappingBudget_returnsConflict() throws Exception {
        when(budgetsService.updateBudget(eq("khanhpham"), eq(10L), any(UpdateBudgetRequest.class)))
                .thenThrow(new BudgetAlreadyExistsException("An active budget already exists for the given category, period, and date range"));

        String body = """
                {
                  "categoryId": 5,
                  "name": "Duplicate Food",
                  "limitAmount": 1000.00,
                  "period": "MONTHLY"
                }
                """;

        mockMvc.perform(put("/api/v1/budgets/10")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void deleteBudget_existingBudget_returnsNoContent() throws Exception {
        doNothing().when(budgetsService).deleteBudget("khanhpham", 10L);

        mockMvc.perform(delete("/api/v1/budgets/10")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isNoContent());

        verify(budgetsService).deleteBudget("khanhpham", 10L);
    }

    @Test
    void deleteBudget_notFoundBudget_returnsNotFound() throws Exception {
        doThrow(new BudgetNotFoundException("Budget not found with id: 999"))
                .when(budgetsService).deleteBudget("khanhpham", 999L);

        mockMvc.perform(delete("/api/v1/budgets/999")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Budget not found with id: 999"));
    }

    @Test
    void deleteBudget_invalidBudgetId_returnsBadRequest() throws Exception {
        mockMvc.perform(delete("/api/v1/budgets/abc")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getBudgetAlerts_returnsOkWithAlertList() throws Exception {
        BudgetAlertResponse exceeded = BudgetAlertResponse.builder()
                .budgetId(10L)
                .name("Monthly Food")
                .categoryId(5L)
                .categoryName("Food")
                .period(BudgetPeriod.MONTHLY)
                .currencyCode("VND")
                .limitAmount(new BigDecimal("1000.00"))
                .spentAmount(new BigDecimal("1200.00"))
                .remainingAmount(new BigDecimal("-200.00"))
                .exceededAmount(new BigDecimal("200.00"))
                .spentPercentage(new BigDecimal("120.00"))
                .alertLevel(BudgetAlertLevel.EXCEEDED)
                .thresholdPercentage(new BigDecimal("100.00"))
                .message("Budget 'Monthly Food' has exceeded its limit (120.00% spent)")
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(5L)
                .build();

        BudgetAlertResponse warning = BudgetAlertResponse.builder()
                .budgetId(11L)
                .name("Monthly Transport")
                .categoryId(6L)
                .categoryName("Transport")
                .period(BudgetPeriod.MONTHLY)
                .currencyCode("VND")
                .limitAmount(new BigDecimal("500.00"))
                .spentAmount(new BigDecimal("425.00"))
                .remainingAmount(new BigDecimal("75.00"))
                .exceededAmount(BigDecimal.ZERO)
                .spentPercentage(new BigDecimal("85.00"))
                .alertLevel(BudgetAlertLevel.WARNING)
                .thresholdPercentage(new BigDecimal("80.00"))
                .message("Budget 'Monthly Transport' has reached 85.00% of its limit")
                .currentPeriodStart(LocalDate.of(2026, 11, 1))
                .currentPeriodEnd(LocalDate.of(2026, 11, 30))
                .daysRemaining(5L)
                .build();

        when(budgetsService.getBudgetAlerts("khanhpham")).thenReturn(List.of(exceeded, warning));

        mockMvc.perform(get("/api/v1/budgets/alerts")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].budgetId").value(10))
                .andExpect(jsonPath("$[0].alertLevel").value("EXCEEDED"))
                .andExpect(jsonPath("$[0].thresholdPercentage").value(100.00))
                .andExpect(jsonPath("$[0].exceededAmount").value(200.00))
                .andExpect(jsonPath("$[0].spentPercentage").value(120.00))
                .andExpect(jsonPath("$[1].budgetId").value(11))
                .andExpect(jsonPath("$[1].alertLevel").value("WARNING"))
                .andExpect(jsonPath("$[1].thresholdPercentage").value(80.00))
                .andExpect(jsonPath("$[1].exceededAmount").value(0));
    }

    @Test
    void getBudgetAlerts_noAlerts_returnsOkWithEmptyList() throws Exception {
        when(budgetsService.getBudgetAlerts("khanhpham")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/budgets/alerts")
                        .principal(new UsernamePasswordAuthenticationToken("khanhpham", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getBudgetAlerts_userNotFound_returnsNotFound() throws Exception {
        when(budgetsService.getBudgetAlerts("missing"))
                .thenThrow(new UsernameNotFoundException("User not found with username: missing"));

        mockMvc.perform(get("/api/v1/budgets/alerts")
                        .principal(new UsernamePasswordAuthenticationToken("missing", null, List.of())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
