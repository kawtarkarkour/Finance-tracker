package com.financetracker.config;

import com.financetracker.model.User;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private UserDetailsService userDetailsService;
    @Mock private FilterChain filterChain;

    private JwtAuthFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private User user;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthFilter(jwtUtil, userDetailsService);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        user = User.builder().email("ada@example.com").enabled(true).build();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void passesThroughWhenAuthorizationHeaderIsMissingOrNotBearer() throws Exception {
        filter.doFilterInternal(request, response, filterChain);
        request.addHeader("Authorization", "Basic credentials");
        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(2)).doFilter(request, response);
        verifyNoInteractions(jwtUtil, userDetailsService);
    }

    @Test
    void passesThroughWhenJwtCannotBeParsed() throws Exception {
        request.addHeader("Authorization", "Bearer malformed");
        when(jwtUtil.extractUsername("malformed")).thenThrow(new IllegalArgumentException("bad token"));

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void setsAuthenticationForAValidBearerToken() throws Exception {
        request.addHeader("Authorization", "Bearer valid");
        when(jwtUtil.extractUsername("valid")).thenReturn(user.getEmail());
        when(userDetailsService.loadUserByUsername(user.getEmail())).thenReturn(user);
        when(jwtUtil.isTokenValid("valid", user)).thenReturn(true);
        when(jwtUtil.isAccessToken("valid")).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertInstanceOf(UsernamePasswordAuthenticationToken.class, authentication);
        assertSame(user, authentication.getPrincipal());
        assertNotNull(authentication.getDetails());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void leavesContextUnauthenticatedForInvalidTokenAndDoesNotReplaceExistingAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer invalid");
        when(jwtUtil.extractUsername("invalid")).thenReturn(user.getEmail());
        when(userDetailsService.loadUserByUsername(user.getEmail())).thenReturn(user);
        when(jwtUtil.isTokenValid("invalid", user)).thenReturn(false);
        filter.doFilterInternal(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        var existing = UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(existing);
        clearInvocations(jwtUtil, userDetailsService);

        filter.doFilterInternal(request, response, filterChain);

        assertSame(existing, SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, times(1)).extractUsername("invalid");
        verifyNoMoreInteractions(jwtUtil);
        verifyNoInteractions(userDetailsService);
        verify(filterChain, times(2)).doFilter(request, response);
    }
}
