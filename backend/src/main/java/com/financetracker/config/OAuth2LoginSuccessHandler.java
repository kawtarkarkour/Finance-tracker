package com.financetracker.config;


import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import com.financetracker.model.User;
import com.financetracker.repository.UserRepository;
import com.financetracker.model.AuthProvider;
import java.io.IOException;
import java.util.UUID;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger logger = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);

    private final UserRepository userRepository;
    private final JwtUtil jwtService; 
    private final PasswordEncoder passwordEncoder;

    @Value("${application.frontend-url:http://localhost:5173}")
    private String frontendUrl = "http://localhost:5173";

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Authentication authentication) throws IOException, ServletException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String fullName = oAuth2User.getAttribute("name");
        String firstName = oAuth2User.getAttribute("given_name");
        String lastName = oAuth2User.getAttribute("family_name");
        logger.info("Google profile name claims: name='{}', given_name='{}', family_name='{}'",
            fullName, firstName, lastName);

        if (firstName == null || firstName.isBlank()) {
            if (fullName != null && !fullName.isBlank()) {
                String[] nameParts = fullName.trim().split("\\s+", 2);
                firstName = nameParts[0];
                if ((lastName == null || lastName.isBlank()) && nameParts.length > 1) {
                    lastName = nameParts[1];
                }
            } else {
                firstName = email.substring(0, email.indexOf('@'));
            }
        }
        if (lastName == null) {
            lastName = "";
        }
        final String resolvedFirstName = firstName;
        final String resolvedLastName = lastName;

        User user = userRepository.findByEmail(email)
            .orElseGet(() -> {
                User newUser = new User();
                newUser.setEmail(email);
                newUser.setFirstName(resolvedFirstName);
                newUser.setLastName(resolvedLastName);
                newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
                newUser.setProvider(AuthProvider.GOOGLE);
                newUser.setEnabled (true);
                
                
                return userRepository.save(newUser);
            });

        String token = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        String displayName = user.getFirstName()
            + (user.getLastName().isBlank() ? "" : " " + user.getLastName());

        String redirectUrl = UriComponentsBuilder.fromUriString(
                frontendUrl.replaceAll("/+$", "") + "/oauth2/redirect")
            .queryParam("token", token)
            .queryParam("refreshToken", refreshToken)
            .queryParam("name", displayName)
            .queryParam("firstName", user.getFirstName())
            .queryParam("lastName", user.getLastName())
            .build().encode().toUriString();

        response.sendRedirect(redirectUrl);
    }
}