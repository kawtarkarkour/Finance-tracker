package com.financetracker.service;

import com.financetracker.config.JwtUtil;
import com.financetracker.config.OAuth2CodeStore;
import com.financetracker.dto.request.*;
import com.financetracker.dto.response.ApiResponse;
import com.financetracker.dto.response.AuthResponse;
import com.financetracker.dto.response.UserResponse;
import com.financetracker.exception.AccountNotVerifiedException;
import com.financetracker.exception.EmailAlreadyExistsException;
import com.financetracker.exception.InvalidTokenException;
import com.financetracker.exception.PasswordMismatchException;
import com.financetracker.exception.TokenExpiredException;
import com.financetracker.model.Token;
import com.financetracker.model.TokenType;
import com.financetracker.model.User;
import com.financetracker.repository.TokenRepository;
import com.financetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private TokenService tokenService;
    @Mock private EmailService emailService;
    @Mock private TokenRepository tokenRepository;
    @Mock private OAuth2CodeStore codeStore;

    @InjectMocks private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(12L)
                .firstName("Ada")
                .lastName("Lovelace")
                .email("ada@example.com")
                .password("encoded-password")
                .enabled(true)
                .build();
    }

    @Test
    void registerSavesUnverifiedUserCreatesTokenAndSendsEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Ada");
        request.setLastName("Lovelace");
        request.setEmail(user.getEmail());
        request.setPassword("password123");
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(tokenService.createEmailVerificationToken(any(User.class))).thenReturn("verification-token");

        ApiResponse response = authService.register(request);

        assertTrue(response.isSuccess());
        verify(userRepository).save(argThat(saved ->
                saved.getEmail().equals(user.getEmail())
                        && saved.getPassword().equals("encoded-password")
                        && !saved.isEnabled()));
        verify(emailService).sendVerificationEmail(user.getEmail(), "Ada", "verification-token");
    }

    @Test
    void registerRejectsAnExistingEmailWithoutSideEffects() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail(user.getEmail());
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> authService.register(request));

        verifyNoInteractions(passwordEncoder, tokenService, emailService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void verifyEmailEnablesUserAndConfirmsToken() {
        Token token = Token.builder()
                .token("verification-token")
                .tokenType(TokenType.EMAIL_VERIFICATION)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .user(user)
                .build();
        when(tokenService.findByToken("verification-token")).thenReturn(Optional.of(token));

        ApiResponse response = authService.verifyEmail("verification-token");

        assertTrue(response.isSuccess());
        assertTrue(user.isEnabled());
        verify(userRepository).save(user);
        verify(tokenService).confirmToken(token);
    }

    @Test
    void verifyEmailDoesNotRepeatConfirmationForConfirmedToken() {
        Token token = Token.builder()
                .tokenType(TokenType.EMAIL_VERIFICATION)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .confirmedAt(LocalDateTime.now())
                .user(user)
                .build();
        when(tokenService.findByToken("verification-token")).thenReturn(Optional.of(token));

        ApiResponse response = authService.verifyEmail("verification-token");

        assertTrue(response.getMessage().contains("already verified"));
        verify(userRepository, never()).save(any());
        verify(tokenService, never()).confirmToken(any());
    }

    @Test
    void verifyEmailRejectsMissingWrongTypeAndExpiredTokens() {
        when(tokenService.findByToken("missing")).thenReturn(Optional.empty());
        Token wrongType = Token.builder().tokenType(TokenType.REFRESH).build();
        Token expired = Token.builder()
                .tokenType(TokenType.EMAIL_VERIFICATION)
                .expiresAt(LocalDateTime.now().minusSeconds(1))
                .build();
        when(tokenService.findByToken("wrong")).thenReturn(Optional.of(wrongType));
        when(tokenService.findByToken("expired")).thenReturn(Optional.of(expired));

        assertThrows(InvalidTokenException.class, () -> authService.verifyEmail("missing"));
        assertThrows(InvalidTokenException.class, () -> authService.verifyEmail("wrong"));
        assertThrows(TokenExpiredException.class, () -> authService.verifyEmail("expired"));
    }

    @Test
    void resendVerificationSendsOnlyForUnverifiedAccount() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        ApiResponse alreadyVerified = authService.resendVerification(user.getEmail());
        assertTrue(alreadyVerified.getMessage().contains("already verified"));
        verify(tokenService, never()).createEmailVerificationToken(any());

        user.setEnabled(false);
        when(tokenService.createEmailVerificationToken(user)).thenReturn("new-token");
        ApiResponse resent = authService.resendVerification(user.getEmail());

        assertTrue(resent.getMessage().contains("resent"));
        verify(emailService).sendVerificationEmail(user.getEmail(), user.getFirstName(), "new-token");
    }

    @Test
    void resendVerificationRejectsUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> authService.resendVerification("missing@example.com"));
    }

    @Test
    void loginAuthenticatesIssuesBothTokensAndPersistsRefreshToken() {
        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("password123");
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwtUtil.generateAccessToken(user)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("refresh-token");
        when(jwtUtil.getJwtExpiration()).thenReturn(60000L);

        AuthResponse response = authService.login(request);

        assertEquals("access-token", response.getAccessToken());
        assertEquals("refresh-token", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(user.getEmail(), response.getUser().getEmail());
        verify(authenticationManager).authenticate(argThat(authentication ->
                authentication instanceof UsernamePasswordAuthenticationToken
                        && authentication.getPrincipal().equals(user.getEmail())
                        && authentication.getCredentials().equals("password123")));
        verify(tokenService).createRefreshToken(user, "refresh-token");
    }

    @Test
    void loginMapsDisabledAccountAndBadCredentialsToExpectedErrors() {
        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("password123");
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("disabled"));
        assertThrows(AccountNotVerifiedException.class, () -> authService.login(request));

        doThrow(new BadCredentialsException("bad"))
                .when(authenticationManager).authenticate(any());
        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class, () -> authService.login(request));
        assertEquals("Invalid email or password", exception.getMessage());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void refreshTokenRotatesAValidRefreshToken() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("old-refresh-token");
        Token storedToken = Token.builder()
                .token("old-refresh-token")
                .tokenType(TokenType.REFRESH)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .user(user)
                .build();
        when(tokenService.findByToken("old-refresh-token")).thenReturn(Optional.of(storedToken));
        when(jwtUtil.isTokenValid("old-refresh-token", user)).thenReturn(true);
        when(jwtUtil.isRefreshToken("old-refresh-token")).thenReturn(true);
        when(jwtUtil.generateAccessToken(user)).thenReturn("new-access");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("new-refresh");
        when(jwtUtil.getJwtExpiration()).thenReturn(60000L);

        AuthResponse response = authService.refreshToken(request);

        assertEquals("new-access", response.getAccessToken());
        assertEquals("new-refresh", response.getRefreshToken());
        verify(tokenService).deleteToken(storedToken);
        verify(tokenService).createRefreshToken(user, "new-refresh");
    }

    @Test
    void refreshTokenRejectsInvalidWrongTypeExpiredAndRevokedTokens() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh");
        when(tokenService.findByToken("refresh")).thenReturn(Optional.empty());
        assertThrows(InvalidTokenException.class, () -> authService.refreshToken(request));

        Token wrongType = Token.builder().tokenType(TokenType.PASSWORD_RESET).build();
        when(tokenService.findByToken("refresh")).thenReturn(Optional.of(wrongType));
        assertThrows(InvalidTokenException.class, () -> authService.refreshToken(request));

        Token expired = Token.builder()
                .tokenType(TokenType.REFRESH)
                .expiresAt(LocalDateTime.now().minusSeconds(1))
                .build();
        when(tokenService.findByToken("refresh")).thenReturn(Optional.of(expired));
        assertThrows(TokenExpiredException.class, () -> authService.refreshToken(request));
        verify(tokenService).deleteToken(expired);

        Token revoked = Token.builder()
                .tokenType(TokenType.REFRESH)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .user(user)
                .build();
        when(tokenService.findByToken("refresh")).thenReturn(Optional.of(revoked));
        when(jwtUtil.isTokenValid("refresh", user)).thenReturn(false);
        assertThrows(InvalidTokenException.class, () -> authService.refreshToken(request));
    }

    @Test
    void changePasswordChecksCurrentAndConfirmationBeforeSaving() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("wrong");
        request.setNewPassword("new-password");
        request.setConfirmPassword("new-password");
        when(passwordEncoder.matches("wrong", user.getPassword())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> authService.changePassword(request, user));

        request.setCurrentPassword("correct");
        when(passwordEncoder.matches("correct", user.getPassword())).thenReturn(true);
        request.setConfirmPassword("different-password");
        assertThrows(PasswordMismatchException.class, () -> authService.changePassword(request, user));

        request.setConfirmPassword("new-password");
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");
        assertTrue(authService.changePassword(request, user).isSuccess());
        assertEquals("encoded-new-password", user.getPassword());
        verify(userRepository).save(user);
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.REFRESH);
    }

    @Test
    void updateProfileTrimsNamesAndReturnsUpdatedUser() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFirstName("  Ada ");
        request.setLastName(" Lovelace  ");
        when(userRepository.save(user)).thenReturn(user);

        UserResponse response = authService.updateProfile(request, user);

        assertEquals("Ada", user.getFirstName());
        assertEquals("Lovelace", user.getLastName());
        assertEquals("Ada", response.getFirstName());
        assertEquals("Lovelace", response.getLastName());
        assertEquals(user.getEmail(), response.getEmail());
        assertEquals(user.getProvider(), response.getProvider());
        verify(userRepository).save(user);
    }

    @Test
    void forgotPasswordDoesNotRevealWhetherEmailExists() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unknown@example.com");
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());

        ApiResponse response = authService.forgotPassword(request);

        assertTrue(response.isSuccess());
        verifyNoInteractions(tokenService, emailService);

        request.setEmail(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(tokenService.createPasswordResetToken(user)).thenReturn("reset-token");
        authService.forgotPassword(request);
        verify(emailService).sendPasswordResetEmail(user.getEmail(), user.getFirstName(), "reset-token");
    }

    @Test
    void resetPasswordValidatesAndConsumesResetToken() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("reset-token");
        request.setNewPassword("new-password");
        request.setConfirmPassword("mismatch");
        assertThrows(PasswordMismatchException.class, () -> authService.resetPassword(request));

        request.setConfirmPassword("new-password");
        when(tokenService.findByToken("reset-token")).thenReturn(Optional.empty());
        assertThrows(InvalidTokenException.class, () -> authService.resetPassword(request));

        Token wrongType = Token.builder().tokenType(TokenType.REFRESH).build();
        when(tokenService.findByToken("reset-token")).thenReturn(Optional.of(wrongType));
        assertThrows(InvalidTokenException.class, () -> authService.resetPassword(request));

        Token expired = Token.builder()
                .tokenType(TokenType.PASSWORD_RESET)
                .expiresAt(LocalDateTime.now().minusSeconds(1))
                .build();
        when(tokenService.findByToken("reset-token")).thenReturn(Optional.of(expired));
        assertThrows(TokenExpiredException.class, () -> authService.resetPassword(request));

        Token valid = Token.builder()
                .tokenType(TokenType.PASSWORD_RESET)
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .user(user)
                .build();
        when(tokenService.findByToken("reset-token")).thenReturn(Optional.of(valid));
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-reset-password");
        assertTrue(authService.resetPassword(request).isSuccess());
        assertEquals("encoded-reset-password", user.getPassword());
        verify(userRepository).save(user);
        verify(tokenService).deleteToken(valid);
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.REFRESH);
    }

    @Test
    void exchangeOAuth2CodeIssuesTokensAndRejectsUnknownCode() {
        when(codeStore.consume("bad")).thenReturn(Optional.empty());
        assertThrows(InvalidTokenException.class, () -> authService.exchangeOAuth2Code("bad"));

        when(codeStore.consume("good")).thenReturn(Optional.of(user.getEmail()));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwtUtil.generateAccessToken(user)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("refresh-token");

        assertEquals("access-token", authService.exchangeOAuth2Code("good").getAccessToken());
        verify(tokenService).createRefreshToken(user, "refresh-token");
    }

    @Test
    void logoutRevokesRefreshTokensForCurrentUser() {
        ApiResponse response = authService.logout(user);

        assertTrue(response.isSuccess());
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.REFRESH);
    }
}
