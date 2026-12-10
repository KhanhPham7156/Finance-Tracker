package com.khanhpham.financetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.khanhpham.financetracker.config.SecurityConfig;
import com.khanhpham.financetracker.dto.request.CreateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.request.UpdateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.exception.CategoryNotFoundException;
import com.khanhpham.financetracker.exception.GlobalExceptionHandler;
import com.khanhpham.financetracker.exception.RecurringTransactionNotFoundException;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.enums.RecurringFrequency;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.security.AuthEntryPointJwt;
import com.khanhpham.financetracker.security.JwtAuthenticationFilter;
import com.khanhpham.financetracker.security.JwtUtils;
import com.khanhpham.financetracker.security.RateLimitingFilter;
import com.khanhpham.financetracker.security.UserDetailsImpl;
import com.khanhpham.financetracker.security.UserDetailsServiceImpl;
import com.khanhpham.financetracker.service.RateLimiterService;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RecurringTransactionsController.class)
@Import({
        SecurityConfig.class,
        AuthEntryPointJwt.class,
        JwtAuthenticationFilter.class,
        RateLimitingFilter.class,
        GlobalExceptionHandler.class
})
class RecurringTransactionsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecurringTransactionsService recurringTransactionsService;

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

    private CreateRecurringTransactionRequest validCreateRequest() {
        return CreateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("EVN")
                .location("HCMC")
                .description("Monthly electricity")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2027, 12, 1))
                .isActive(true)
                .build();
    }

    private UpdateRecurringTransactionRequest validUpdateRequest() {
        return UpdateRecurringTransactionRequest.builder()
                .accountId(10L)
                .categoryId(20L)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("EVN")
                .location("HCMC")
                .description("Monthly electricity")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2027, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 15))
                .isActive(true)
                .build();
    }

    private RecurringTransactionResponse sampleResponse(Long id, boolean isActive) {
        return RecurringTransactionResponse.builder()
                .id(id)
                .userId(1L)
                .accountId(10L)
                .accountName("Main Bank")
                .categoryId(20L)
                .categoryName("Utilities")
                .categoryType(CategoryType.EXPENSE)
                .amount(new BigDecimal("1500000.00"))
                .currencyCode("VND")
                .merchant("EVN")
                .location("HCMC")
                .description("Monthly electricity")
                .frequency(RecurringFrequency.MONTHLY)
                .startDate(LocalDate.of(2026, 12, 1))
                .nextExecutionDate(LocalDate.of(2026, 12, 1))
                .isActive(isActive)
                .build();
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveOmitted_returns200WithSchedules() throws Exception {
        List<RecurringTransactionResponse> responses = List.of(
                sampleResponse(100L, true),
                sampleResponse(101L, false)
        );
        when(recurringTransactionsService.getRecurringTransactions("alice", null)).thenReturn(responses);

        mockMvc.perform(get("/api/v1/recurring-transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].userId").value(1))
                .andExpect(jsonPath("$[0].accountId").value(10))
                .andExpect(jsonPath("$[0].accountName").value("Main Bank"))
                .andExpect(jsonPath("$[0].categoryId").value(20))
                .andExpect(jsonPath("$[0].categoryName").value("Utilities"))
                .andExpect(jsonPath("$[0].categoryType").value("EXPENSE"))
                .andExpect(jsonPath("$[0].amount").value(1500000.00))
                .andExpect(jsonPath("$[0].currencyCode").value("VND"))
                .andExpect(jsonPath("$[0].merchant").value("EVN"))
                .andExpect(jsonPath("$[0].frequency").value("MONTHLY"))
                .andExpect(jsonPath("$[0].startDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].nextExecutionDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].isActive").value(true))
                .andExpect(jsonPath("$[1].id").value(101))
                .andExpect(jsonPath("$[1].isActive").value(false));

        verify(recurringTransactionsService).getRecurringTransactions("alice", null);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveTrue_returns200AndPassesFilterToService() throws Exception {
        when(recurringTransactionsService.getRecurringTransactions("alice", true))
                .thenReturn(List.of(sampleResponse(100L, true)));

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].isActive").value(true));

        verify(recurringTransactionsService).getRecurringTransactions("alice", true);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenIsActiveFalse_returns200AndPassesFilterToService() throws Exception {
        when(recurringTransactionsService.getRecurringTransactions("alice", false))
                .thenReturn(List.of(sampleResponse(101L, false)));

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].isActive").value(false));

        verify(recurringTransactionsService).getRecurringTransactions("alice", false);
    }

    @Test
    @WithMockUser(username = "alice")
    void getRecurringTransactions_whenInvalidIsActiveParam_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .param("isActive", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void getRecurringTransactions_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/recurring-transactions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void getRecurringTransactions_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(get("/api/v1/recurring-transactions")
                        .header("Authorization", "Bearer disabled-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenValid_returns201WithResponse() throws Exception {
        RecurringTransactionResponse response = sampleResponse(100L, true);
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.accountId").value(10))
                .andExpect(jsonPath("$.accountName").value("Main Bank"))
                .andExpect(jsonPath("$.categoryId").value(20))
                .andExpect(jsonPath("$.categoryName").value("Utilities"))
                .andExpect(jsonPath("$.categoryType").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value(1500000.00))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.merchant").value("EVN"))
                .andExpect(jsonPath("$.location").value("HCMC"))
                .andExpect(jsonPath("$.description").value("Monthly electricity"))
                .andExpect(jsonPath("$.frequency").value("MONTHLY"))
                .andExpect(jsonPath("$.startDate").value("2026-12-01"))
                .andExpect(jsonPath("$.nextExecutionDate").value("2026-12-01"))
                .andExpect(jsonPath("$.isActive").value(true));

        verify(recurringTransactionsService).createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class));
    }

    static Stream<Arguments> invalidCreateRequests() {
        return Stream.of(
                Arguments.of("accountId", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAccountId(null)),
                Arguments.of("categoryId", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCategoryId(null)),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(null)),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("0.00"))),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("-0.01"))),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("10.009"))),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("10.500"))),
                Arguments.of("amount", (Consumer<CreateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("99999999999999999.99"))),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode("US")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode("")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode("   ")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode(" us")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode(" v ")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode("USDD")),
                Arguments.of("currencyCode", (Consumer<CreateRecurringTransactionRequest>) r -> r.setCurrencyCode("123")),
                Arguments.of("frequency", (Consumer<CreateRecurringTransactionRequest>) r -> r.setFrequency(null)),
                Arguments.of("merchant", (Consumer<CreateRecurringTransactionRequest>) r -> r.setMerchant("M".repeat(256))),
                Arguments.of("location", (Consumer<CreateRecurringTransactionRequest>) r -> r.setLocation("L".repeat(256)))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "9999999999999999.99"})
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenValidBoundaryAmount_returns201(String amountValue) throws Exception {
        CreateRecurringTransactionRequest request = validCreateRequest();
        request.setAmount(new BigDecimal(amountValue));
        RecurringTransactionResponse response = sampleResponse(100L, true);
        response.setAmount(new BigDecimal(amountValue));
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100));

        ArgumentCaptor<CreateRecurringTransactionRequest> captor = ArgumentCaptor.forClass(CreateRecurringTransactionRequest.class);
        verify(recurringTransactionsService).createRecurringTransaction(eq("alice"), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getAmount()).isEqualByComparingTo(amountValue);
    }

    @Test
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenMaxLengthMerchantAndLocation_returns201() throws Exception {
        String maxMerchant = "M".repeat(255);
        String maxLocation = "L".repeat(255);
        CreateRecurringTransactionRequest request = validCreateRequest();
        request.setMerchant(maxMerchant);
        request.setLocation(maxLocation);
        RecurringTransactionResponse response = sampleResponse(100L, true);
        response.setMerchant(maxMerchant);
        response.setLocation(maxLocation);
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchant").value(maxMerchant))
                .andExpect(jsonPath("$.location").value(maxLocation));

        verify(recurringTransactionsService).createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class));
    }

    @ParameterizedTest
    @MethodSource("invalidCreateRequests")
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenBeanValidationFails_returns400(
            String expectedField,
            Consumer<CreateRecurringTransactionRequest> mutator) throws Exception {
        CreateRecurringTransactionRequest request = validCreateRequest();
        mutator.accept(request);

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details." + expectedField).exists());

        verifyNoInteractions(recurringTransactionsService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{invalid-json",
            "{\"accountId\":10,\"categoryId\":20,\"amount\":100.00,\"frequency\":\"DAILY\"}"
    })
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenMalformedJsonOrInvalidEnum_returns400(String rawBody) throws Exception {
        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenServiceThrowsIllegalArgument_returns400() throws Exception {
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenThrow(new IllegalArgumentException("endDate must not be before startDate"));

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("endDate must not be before startDate"));
    }

    @Test
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenAccountNotFound_returns404() throws Exception {
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenThrow(new AccountNotFoundException("Account not found with id: 10"));

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Account not found with id: 10"));
    }

    @Test
    @WithMockUser(username = "alice")
    void createRecurringTransaction_whenCategoryNotFound_returns404() throws Exception {
        when(recurringTransactionsService.createRecurringTransaction(eq("alice"), any(CreateRecurringTransactionRequest.class)))
                .thenThrow(new CategoryNotFoundException("Category not found with id: 20"));

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Category not found with id: 20"));
    }

    @Test
    void createRecurringTransaction_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void createRecurringTransaction_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(post("/api/v1/recurring-transactions")
                        .header("Authorization", "Bearer disabled-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenValid_returns200WithUpdatedResponse() throws Exception {
        RecurringTransactionResponse response = sampleResponse(100L, true);
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.accountId").value(10))
                .andExpect(jsonPath("$.categoryId").value(20))
                .andExpect(jsonPath("$.amount").value(1500000.00))
                .andExpect(jsonPath("$.currencyCode").value("VND"))
                .andExpect(jsonPath("$.frequency").value("MONTHLY"))
                .andExpect(jsonPath("$.isActive").value(true));

        verify(recurringTransactionsService).updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class));
    }

    static Stream<Arguments> invalidUpdateRequests() {
        return Stream.of(
                Arguments.of("categoryId", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCategoryId(null)),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(null)),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("0.00"))),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("-0.01"))),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("10.009"))),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("10.500"))),
                Arguments.of("amount", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setAmount(new BigDecimal("99999999999999999.99"))),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode("US")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode("")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode("   ")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode(" us")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode(" v ")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode("USDD")),
                Arguments.of("currencyCode", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setCurrencyCode("123")),
                Arguments.of("frequency", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setFrequency(null)),
                Arguments.of("merchant", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setMerchant("M".repeat(256))),
                Arguments.of("location", (Consumer<UpdateRecurringTransactionRequest>) r -> r.setLocation("L".repeat(256)))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "9999999999999999.99"})
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenValidBoundaryAmount_returns200(String amountValue) throws Exception {
        UpdateRecurringTransactionRequest request = validUpdateRequest();
        request.setAmount(new BigDecimal(amountValue));
        RecurringTransactionResponse response = sampleResponse(100L, true);
        response.setAmount(new BigDecimal(amountValue));
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100));

        ArgumentCaptor<UpdateRecurringTransactionRequest> captor = ArgumentCaptor.forClass(UpdateRecurringTransactionRequest.class);
        verify(recurringTransactionsService).updateRecurringTransaction(eq("alice"), eq(100L), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getAmount()).isEqualByComparingTo(amountValue);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenMaxLengthMerchantAndLocation_returns200() throws Exception {
        String maxMerchant = "M".repeat(255);
        String maxLocation = "L".repeat(255);
        UpdateRecurringTransactionRequest request = validUpdateRequest();
        request.setMerchant(maxMerchant);
        request.setLocation(maxLocation);
        RecurringTransactionResponse response = sampleResponse(100L, true);
        response.setMerchant(maxMerchant);
        response.setLocation(maxLocation);
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchant").value(maxMerchant))
                .andExpect(jsonPath("$.location").value(maxLocation));

        verify(recurringTransactionsService).updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class));
    }

    @ParameterizedTest
    @MethodSource("invalidUpdateRequests")
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenBeanValidationFails_returns400(
            String expectedField,
            Consumer<UpdateRecurringTransactionRequest> mutator) throws Exception {
        UpdateRecurringTransactionRequest request = validUpdateRequest();
        mutator.accept(request);

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details." + expectedField).exists());

        verifyNoInteractions(recurringTransactionsService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{invalid-json",
            "{\"categoryId\":20,\"amount\":100.00,\"frequency\":\"DAILY\"}"
    })
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenMalformedJsonOrInvalidEnum_returns400(String rawBody) throws Exception {
        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenMalformedIdPathVariable_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/recurring-transactions/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenServiceThrowsIllegalArgument_returns400() throws Exception {
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenThrow(new IllegalArgumentException("nextExecutionDate must not be before startDate"));

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("nextExecutionDate must not be before startDate"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenScheduleNotFound_returns404() throws Exception {
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(999L), any(UpdateRecurringTransactionRequest.class)))
                .thenThrow(new RecurringTransactionNotFoundException("Recurring transaction not found with id: 999"));

        mockMvc.perform(put("/api/v1/recurring-transactions/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurring transaction not found with id: 999"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenAccountNotFound_returns404() throws Exception {
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenThrow(new AccountNotFoundException("Account not found with id: 10"));

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Account not found with id: 10"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenCategoryNotFound_returns404() throws Exception {
        when(recurringTransactionsService.updateRecurringTransaction(eq("alice"), eq(100L), any(UpdateRecurringTransactionRequest.class)))
                .thenThrow(new CategoryNotFoundException("Category not found with id: 20"));

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Category not found with id: 20"));
    }

    @Test
    @WithMockUser(username = "alice")
    void updateRecurringTransaction_whenMissingIdPath_returns405() throws Exception {
        mockMvc.perform(put("/api/v1/recurring-transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void updateRecurringTransaction_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void updateRecurringTransaction_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(put("/api/v1/recurring-transactions/100")
                        .header("Authorization", "Bearer disabled-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteRecurringTransaction_whenValid_returns204NoContent() throws Exception {
        doNothing().when(recurringTransactionsService).deleteRecurringTransaction("alice", 100L);

        mockMvc.perform(delete("/api/v1/recurring-transactions/100"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(recurringTransactionsService).deleteRecurringTransaction("alice", 100L);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteRecurringTransaction_whenMalformedIdPathVariable_returns400() throws Exception {
        mockMvc.perform(delete("/api/v1/recurring-transactions/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteRecurringTransaction_whenScheduleNotFound_returns404() throws Exception {
        doThrow(new RecurringTransactionNotFoundException("Recurring transaction not found with id: 999"))
                .when(recurringTransactionsService).deleteRecurringTransaction("alice", 999L);

        mockMvc.perform(delete("/api/v1/recurring-transactions/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Recurring transaction not found with id: 999"));
    }

    @Test
    @WithMockUser(username = "alice")
    void deleteRecurringTransaction_whenMissingIdPath_returns405() throws Exception {
        mockMvc.perform(delete("/api/v1/recurring-transactions"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void deleteRecurringTransaction_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/api/v1/recurring-transactions/100"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(recurringTransactionsService);
    }

    @Test
    void deleteRecurringTransaction_whenUserDisabled_returns403() throws Exception {
        Users disabledUser = Users.builder()
                .id(5L)
                .username("disabled")
                .email("disabled@example.com")
                .password("encoded")
                .role(UserRole.USER)
                .isActive(false)
                .build();
        when(jwtUtils.validateJwtToken("disabled-token")).thenReturn(true);
        when(jwtUtils.getUsernameFromJwtToken("disabled-token")).thenReturn("disabled");
        when(userDetailsService.loadUserByUsername("disabled")).thenReturn(UserDetailsImpl.build(disabledUser));

        mockMvc.perform(delete("/api/v1/recurring-transactions/100")
                        .header("Authorization", "Bearer disabled-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(recurringTransactionsService);
    }
}
