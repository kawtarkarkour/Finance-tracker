package com.financetracker.controller;

import com.financetracker.dto.request.LoginRequest;
import com.financetracker.dto.request.RegisterRequest;
import com.financetracker.dto.request.UpdateProfileRequest;
import com.financetracker.dto.response.ApiResponse;
import com.financetracker.dto.response.AuthResponse;
import com.financetracker.model.User;
import com.financetracker.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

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
    void verifyEmailRedirectsToConfiguredFrontendLoginAfterSuccessfulVerification() {
        AuthService service = mock(AuthService.class);
        AuthController controller = new AuthController(service);
        ReflectionTestUtils.setField(controller, "frontendUrl", "https://finance.example.com/");

        var response = controller.verifyEmail("verification-token");

        assertEquals(HttpStatus.SEE_OTHER, response.getStatusCode());
        assertEquals("https://finance.example.com/login?verified=true",
                response.getHeaders().getLocation().toString());
        verify(service).verifyEmail("verification-token");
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
        assertEquals(user.getProvider(), controller.me(user).getBody().getProvider());
        verify(service).logout(user);
    }

    @Test
    void updateProfileDelegatesRequestAndAuthenticatedUser() {
        AuthService service = mock(AuthService.class);
        AuthController controller = new AuthController(service);
        User user = User.builder().id(8L).firstName("Ada").lastName("Lovelace")
                .email("ada@example.com").enabled(true).build();
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFirstName("Ada");
        request.setLastName("Lovelace");
        var updatedProfile = com.financetracker.dto.response.UserResponse.builder()
                .id(user.getId()).firstName("Ada").lastName("Lovelace")
                .email(user.getEmail()).enabled(true).build();
        when(service.updateProfile(request, user)).thenReturn(updatedProfile);

        assertSame(updatedProfile, controller.updateProfile(request, user).getBody());
        verify(service).updateProfile(request, user);
    }
}
