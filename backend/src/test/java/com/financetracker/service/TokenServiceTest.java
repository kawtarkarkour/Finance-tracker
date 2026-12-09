package com.financetracker.service;

import com.financetracker.model.Token;
import com.financetracker.model.TokenType;
import com.financetracker.model.User;
import com.financetracker.repository.TokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock private TokenRepository tokenRepository;
    @InjectMocks private TokenService tokenService;

    private final User user = User.builder().email("ada@example.com").build();

    @Test
    void createsEmailVerificationTokenAndInvalidatesPreviousOnes() {
        when(tokenRepository.save(any(Token.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String value = tokenService.createEmailVerificationToken(user);

        assertNotNull(value);
        assertDoesNotThrow(() -> java.util.UUID.fromString(value));
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.EMAIL_VERIFICATION);
        verify(tokenRepository).save(argThat(token ->
                token.getUser() == user
                        && token.getTokenType() == TokenType.EMAIL_VERIFICATION
                        && Duration.between(LocalDateTime.now(), token.getExpiresAt()).toHours() == 23));
    }

    @Test
    void createsPasswordResetAndRefreshTokensWithTheirExpectedLifetimes() {
        when(tokenRepository.save(any(Token.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String resetValue = tokenService.createPasswordResetToken(user);
        String refreshValue = tokenService.createRefreshToken(user, "signed-refresh");

        assertNotNull(resetValue);
        assertEquals("signed-refresh", refreshValue);
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.PASSWORD_RESET);
        verify(tokenRepository).deleteByUserAndTokenType(user, TokenType.REFRESH);
        verify(tokenRepository).save(argThat(token ->
                token.getTokenType() == TokenType.PASSWORD_RESET
                        && Duration.between(LocalDateTime.now(), token.getExpiresAt()).toMinutes() >= 29));
        verify(tokenRepository).save(argThat(token ->
                token.getTokenType() == TokenType.REFRESH
                        && token.getToken().equals("signed-refresh")
                        && Duration.between(LocalDateTime.now(), token.getExpiresAt()).toDays() == 6));
    }

    @Test
    void delegatesTokenLookupConfirmationAndDeletion() {
        Token token = Token.builder().token("opaque").build();
        when(tokenRepository.findByToken("opaque")).thenReturn(Optional.of(token));

        assertEquals(Optional.of(token), tokenService.findByToken("opaque"));
        tokenService.confirmToken(token);
        tokenService.deleteToken(token);

        assertTrue(token.isConfirmed());
        verify(tokenRepository).save(token);
        verify(tokenRepository).delete(token);
    }
}
