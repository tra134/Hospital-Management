package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.constant.DemoRole;
import com.Hospital.api.modules.account.service.IDemoLoginServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DemoAuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IDemoLoginServices demoLoginServices;

    @InjectMocks
    private DemoAuthController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private org.springframework.test.web.servlet.ResultActions postRole(String body) throws Exception {
        return mockMvc.perform(post("/api/auth/demo-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    @DisplayName("POST /api/auth/demo-login - returns the token in the same shape as a normal login")
    void demoLogin_returnsToken() throws Exception {
        when(demoLoginServices.demoLogin(eq(DemoRole.HeadDoctor), anyString())).thenReturn("jwt-token");

        postRole("{\"role\":\"HeadDoctor\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Login success")))
                .andExpect(jsonPath("$.statusCode", is(200)))
                .andExpect(jsonPath("$.data", is("jwt-token")));
    }

    @Test
    @DisplayName("POST /api/auth/demo-login - an unknown role is a 400 and never reaches the service")
    void demoLogin_unknownRole() throws Exception {
        postRole("{\"role\":\"Root\"}").andExpect(status().isBadRequest());
        verifyNoInteractions(demoLoginServices);
    }

    @Test
    @DisplayName("POST /api/auth/demo-login - a missing role is a 400")
    void demoLogin_missingRole() throws Exception {
        postRole("{}").andExpect(status().isBadRequest());
        verifyNoInteractions(demoLoginServices);
    }

    @Test
    @DisplayName("POST /api/auth/demo-login - the rate limit maps to 429")
    void demoLogin_rateLimited() throws Exception {
        when(demoLoginServices.demoLogin(eq(DemoRole.Admin), anyString()))
                .thenThrow(new StatusCodeException("Too many demo logins, try again later", 429));

        postRole("{\"role\":\"Admin\"}")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success", is(false)));
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(IDemoLoginServices.class, () -> mock(IDemoLoginServices.class))
            .withUserConfiguration(DemoAuthController.class);

    @Test
    @DisplayName("The controller is not registered unless app.demo.enabled=true")
    void controller_onlyWhenEnabled() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DemoAuthController.class));
        contextRunner.withPropertyValues("app.demo.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(DemoAuthController.class));
        contextRunner.withPropertyValues("app.demo.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(DemoAuthController.class));        contextRunner.withPropertyValues("app.demo.enabled=true", "spring.profiles.active=prod")
                .run(context -> assertThat(context).doesNotHaveBean(DemoAuthController.class));
    }
}
