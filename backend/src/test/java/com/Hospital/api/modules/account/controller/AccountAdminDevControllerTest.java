package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.account.service.IAccountServices;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountAdminDevControllerTest {

    @Test
    @DisplayName("GET /api/admin/accounts/otp-test/{phone} - returns the service result")
    void otpTest_success() throws Exception {
        IAccountServices accountServices = mock(IAccountServices.class);
        when(accountServices.otpTest("0900000000")).thenReturn("123456");
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new AccountAdminDevController(accountServices))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/admin/accounts/otp-test/{phone}", "0900000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", is("123456")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"dev", "test", "prod", "default"})
    @DisplayName("The OTP test controller is registered only in the dev and test profiles")
    void registeredOnlyInDevAndTest(String profile) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles(profile);
            context.registerBean(IAccountServices.class, () -> mock(IAccountServices.class));
            context.register(AccountAdminDevController.class);
            context.refresh();

            boolean expected = profile.equals("dev") || profile.equals("test");
            assertEquals(expected, context.getBeanNamesForType(AccountAdminDevController.class).length == 1);
        }
    }
}
