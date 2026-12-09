package com.financetracker.controller;

import com.financetracker.dto.request.LoginRequest;
import com.financetracker.dto.request.RegisterRequest;
import com.financetracker.dto.response.ApiResponse;
import com.financetracker.dto.response.AuthResponse;
import com.financetracker.model.User;
import com.financetracker.service.AuthService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Test
    void registerAndLoginReturnSuccessfulServiceResponses() {
        AuthService service = mock(AuthService.class);
        AuthController controller = new AuthController(service);
        RegisterRequest registerRequest = new RegisterRequest();
        ApiResponse registration = ApiResponse.ok("check your email");
        when(service.register(registerRequest)).thenReturn(registration);
        LoginRequest loginRequest = new LoginRequest();
        AuthResponse login = AuthResponse.builder().accessToken("access").refreshToken("refresh").build();
        when(service.login(loginRequest)).thenReturn(login);

        assertSame(registration, controller.register(registerRequest).getBody());
        assertSame(login, controller.login(loginRequest).getBody());
        verify(service).register(registerRequest);
        verify(service).login(loginRequest);
    }

    @Test
    void protectedActionsDelegateCurrentPrincipalAndMeReturnsUserProfile() {
        AuthService service = mock(AuthService.class);
        AuthController controller = new AuthController(service);
        User user = User.builder().id(5L).firstName("Ada").lastName("Lovelace")
                .email("ada@example.com").enabled(true).build();
        ApiResponse actionResponse = ApiResponse.ok("done");
        when(service.logout(user)).thenReturn(actionResponse);

        assertSame(actionResponse, controller.logout(user).getBody());
        assertEquals(5L, controller.me(user).getBody().getId());
        assertEquals("Ada", controller.me(user).getBody().getFirstName());
        assertEquals("ada@example.com", controller.me(user).getBody().getEmail());
        assertTrue(controller.me(user).getBody().isEnabled());
        verify(service).logout(user);
    }
}
