package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.account.dto.response.FilteredAccountsResponse;
import com.Hospital.api.modules.account.service.IAccountServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AccountAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IAccountServices accountServices;

    @InjectMocks
    private AccountAdminController accountAdminController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(accountAdminController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/admin/accounts/filtered - uses defaults and returns the page")
    void getFiltered_defaults() throws Exception {
        FilteredAccountsResponse page = new FilteredAccountsResponse(List.of(), 0, 0, 5);
        when(accountServices.getPaginationFilteredAccounts(
                eq(""), eq(0), eq(5), eq(null), eq(List.of(false, true))))
                .thenReturn(page);

        mockMvc.perform(get("/api/admin/accounts/filtered"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get filtered accounts pagination successfully")))
                .andExpect(jsonPath("$.data.limit", is(5)));
    }

    @Test
    @DisplayName("GET /api/admin/accounts/filtered - passes role and status filters")
    void getFiltered_withFilters() throws Exception {
        FilteredAccountsResponse page = new FilteredAccountsResponse(List.of(), 0, 2, 10);
        when(accountServices.getPaginationFilteredAccounts(
                eq("an"), eq(2), eq(10), eq(List.of(Role.DOCTOR)), eq(List.of(false))))
                .thenReturn(page);

        mockMvc.perform(get("/api/admin/accounts/filtered")
                        .param("search", "an")
                        .param("page", "2")
                        .param("limit", "10")
                        .param("accountRole", "DOCTOR")
                        .param("accountStatus", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page", is(2)));
    }

    @Test
    @DisplayName("GET /api/admin/accounts/{userId} - returns 404 when the account is missing")
    void getAccountById_notFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(accountServices.getAccountById(id)).thenThrow(new NotFoundException("Account not found"));

        mockMvc.perform(get("/api/admin/accounts/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/admin/accounts/{userId} - returns the service result")
    void deleteAccount_success() throws Exception {
        UUID id = UUID.randomUUID();
        when(accountServices.deleteAccount(id)).thenReturn(true);

        mockMvc.perform(delete("/api/admin/accounts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Delete account successfully")))
                .andExpect(jsonPath("$.data", is(true)));
    }

    @Test
    @DisplayName("PUT /api/admin/accounts/{userId}/restore - calls restoreAccount")
    void restoreAccount_success() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/admin/accounts/{id}/restore", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Restore account successfully")));

        verify(accountServices).restoreAccount(id);
    }

    @Test
    @DisplayName("GET /api/admin/accounts/otp-test/{phone} - returns the service result")
    void otpTest_success() throws Exception {
        when(accountServices.otpTest("0900000000")).thenReturn("123456");

        mockMvc.perform(get("/api/admin/accounts/otp-test/{phone}", "0900000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", is("123456")));
    }
}
