package com.financetracker.config;

import com.financetracker.model.AuthProvider;
import com.financetracker.model.User;
import com.financetracker.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class OAuth2LoginSuccessHandlerTest {

    @Test
    void createsGoogleUserWithNamesFromProviderAndRedirectsWithTokens() throws Exception {
        UserRepository repository = mock(UserRepository.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        OAuth2LoginSuccessHandler handler =
                new OAuth2LoginSuccessHandler(repository, jwtUtil, passwordEncoder);
        ReflectionTestUtils.setField(handler, "frontendUrl", "https://finance.example/");
        OAuth2User oauthUser = mock(OAuth2User.class);
        Authentication authentication = mock(Authentication.class);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authentication.getPrincipal()).thenReturn(oauthUser);
        when(oauthUser.getAttribute("email")).thenReturn("ada@example.com");
        when(oauthUser.getAttribute("name")).thenReturn("Ada Lovelace");
        when(oauthUser.getAttribute("given_name")).thenReturn("Ada");
        when(oauthUser.getAttribute("family_name")).thenReturn("Lovelace");
        when(repository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-random-password");
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateAccessToken(any(User.class))).thenReturn("access-value");
        when(jwtUtil.generateRefreshToken(any(User.class))).thenReturn("refresh-value");

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        assertTrue(response.getRedirectedUrl().startsWith(
                "https://finance.example/oauth2/redirect?"));
        var savedUserCaptor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(repository).save(savedUserCaptor.capture());
        User savedUser = savedUserCaptor.getValue();
        assertEquals("Ada", savedUser.getFirstName());
        assertEquals("Lovelace", savedUser.getLastName());
        assertEquals(AuthProvider.GOOGLE, savedUser.getProvider());
        assertTrue(savedUser.isEnabled());
        assertEquals("encoded-random-password", savedUser.getPassword());

        var query = UriComponentsBuilder.fromUriString(response.getRedirectedUrl())
                .build(true).getQueryParams();
        assertEquals("access-value", query.getFirst("token"));
        assertEquals("refresh-value", query.getFirst("refreshToken"));
        assertEquals("Ada%20Lovelace", query.getFirst("name"));
        assertEquals(HttpServletResponse.SC_FOUND, response.getStatus());
    }

    @Test
    void derivesNamesFromFullNameWhenDedicatedClaimsAreMissing() throws Exception {
        UserRepository repository = mock(UserRepository.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        OAuth2LoginSuccessHandler handler =
                new OAuth2LoginSuccessHandler(repository, jwtUtil, passwordEncoder);
        OAuth2User oauthUser = mock(OAuth2User.class);
        Authentication authentication = mock(Authentication.class);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authentication.getPrincipal()).thenReturn(oauthUser);
        when(oauthUser.getAttribute("email")).thenReturn("ada@example.com");
        when(oauthUser.getAttribute("name")).thenReturn("  Ada   Lovelace Byron ");
        when(oauthUser.getAttribute("given_name")).thenReturn(null);
        when(oauthUser.getAttribute("family_name")).thenReturn(null);
        when(repository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateAccessToken(any(User.class))).thenReturn("access");
        when(jwtUtil.generateRefreshToken(any(User.class))).thenReturn("refresh");

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        verify(repository).save(argThat(saved ->
                saved.getFirstName().equals("Ada")
                        && saved.getLastName().equals("Lovelace Byron")));
    }

    @Test
    void reusesExistingUserWithoutChangingCredentialsOrSaving() throws Exception {
        UserRepository repository = mock(UserRepository.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        OAuth2LoginSuccessHandler handler =
                new OAuth2LoginSuccessHandler(repository, jwtUtil, passwordEncoder);
        OAuth2User oauthUser = mock(OAuth2User.class);
        Authentication authentication = mock(Authentication.class);
        MockHttpServletResponse response = new MockHttpServletResponse();
        User existing = User.builder().email("ada@example.com").firstName("Ada")
                .lastName("Lovelace").password("original-password").build();
        when(authentication.getPrincipal()).thenReturn(oauthUser);
        when(oauthUser.getAttribute("email")).thenReturn("ada@example.com");
        when(oauthUser.getAttribute("name")).thenReturn("Other Name");
        when(oauthUser.getAttribute("given_name")).thenReturn("Other");
        when(oauthUser.getAttribute("family_name")).thenReturn("Name");
        when(repository.findByEmail("ada@example.com")).thenReturn(Optional.of(existing));
        when(jwtUtil.generateAccessToken(existing)).thenReturn("access");
        when(jwtUtil.generateRefreshToken(existing)).thenReturn("refresh");

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        assertTrue(response.getRedirectedUrl().contains("name=Ada%20Lovelace"));
        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
