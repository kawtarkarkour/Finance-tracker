package com.financetracker.config;

import com.financetracker.model.User;
import com.financetracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApplicationConfigTest {

    @Test
    void userDetailsServiceLooksUpUsersByEmail() {
        UserRepository repository = mock(UserRepository.class);
        User expected = User.builder().email("ada@example.com").build();
        when(repository.findByEmail(expected.getEmail())).thenReturn(Optional.of(expected));
        UserDetailsService service = new ApplicationConfig(repository).userDetailsService();

        assertSame(expected, service.loadUserByUsername(expected.getEmail()));
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing@example.com"));
    }

    @Test
    void configuresBCryptPasswordEncoder() {
        var encoder = new ApplicationConfig(mock(UserRepository.class)).passwordEncoder();

        assertInstanceOf(BCryptPasswordEncoder.class, encoder);
        String encoded = encoder.encode("a-strong-password");
        assertTrue(encoder.matches("a-strong-password", encoded));
        assertFalse(encoder.matches("another-password", encoded));
    }
}
