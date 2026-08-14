package com.taxease;

import com.taxease.controller.AdminController;
import com.taxease.controller.UserController;
import com.taxease.dto.response.AdminStatsResponse;
import com.taxease.dto.response.UserProfileResponse;
import com.taxease.security.CustomUserDetailsService;
import com.taxease.security.JwtAuthenticationEntryPoint;
import com.taxease.security.JwtTokenProvider;
import com.taxease.service.AdminService;
import com.taxease.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private AdminService adminService;

    @Test
    @DisplayName("Unauthenticated request to /api/v1/users/me should return HTTP 401 Unauthorized")
    void testUnauthenticatedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "user@taxease.com", roles = {"USER"})
    @DisplayName("ROLE_USER accessing /api/v1/users/me should succeed with HTTP 200")
    void testUserAccessToUserEndpoint() throws Exception {
        UserProfileResponse mockProfile = UserProfileResponse.builder()
                .userId(1L)
                .email("user@taxease.com")
                .fullName("Regular User")
                .roles(Collections.singletonList("ROLE_USER"))
                .build();

        when(userService.getMyProfile(any())).thenReturn(mockProfile);

        mockMvc.perform(get("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("user@taxease.com"));
    }

    @Test
    @WithMockUser(username = "user@taxease.com", roles = {"USER"})
    @DisplayName("ROLE_USER accessing /api/v1/admin/stats should be FORBIDDEN (HTTP 403)")
    void testUserForbiddenFromAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/stats")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "admin@taxease.com", roles = {"ADMIN"})
    @DisplayName("ROLE_ADMIN accessing /api/v1/admin/stats should succeed with HTTP 200")
    void testAdminAccessToAdminEndpoint() throws Exception {
        AdminStatsResponse mockStats = AdminStatsResponse.builder()
                .totalUsers(50)
                .activeUsers(48)
                .totalTaxCalculations(120)
                .averageTaxCalculated(BigDecimal.valueOf(45000))
                .build();

        when(adminService.getSystemStats()).thenReturn(mockStats);

        mockMvc.perform(get("/api/v1/admin/stats")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalUsers").value(50));
    }
}
