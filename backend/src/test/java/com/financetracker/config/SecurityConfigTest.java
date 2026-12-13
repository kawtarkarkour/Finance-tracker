package com.financetracker.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityConfigTest {

    @Test
    void corsConfigurationAllowsTheFrontendAndExpectedApiMethods() {
        SecurityConfig config = new SecurityConfig(
                mock(JwtAuthFilter.class),
                mock(org.springframework.security.authentication.AuthenticationProvider.class),
                mock(OAuth2LoginSuccessHandler.class));

        CorsConfiguration cors = config.corsConfigurationSource()
                .getCorsConfiguration(new org.springframework.mock.web.MockHttpServletRequest());

        assertNotNull(cors);
        assertEquals(java.util.List.of("http://localhost:5173"), cors.getAllowedOrigins());
        assertTrue(cors.getAllowedMethods().containsAll(
                java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")));
        assertTrue(cors.getAllowedHeaders().containsAll(
                java.util.List.of("Authorization", "Content-Type")));
    }

    @Test
    void corsConfigurationUsesTheConfiguredFrontendOrigin() {
        SecurityConfig config = new SecurityConfig(
                mock(JwtAuthFilter.class),
                mock(org.springframework.security.authentication.AuthenticationProvider.class),
                mock(OAuth2LoginSuccessHandler.class));
        ReflectionTestUtils.setField(config, "frontendUrl", "https://finance.example/");

        CorsConfiguration cors = config.corsConfigurationSource()
                .getCorsConfiguration(new org.springframework.mock.web.MockHttpServletRequest());

        assertNotNull(cors);
        assertEquals(java.util.List.of("https://finance.example"), cors.getAllowedOrigins());
    }
}
