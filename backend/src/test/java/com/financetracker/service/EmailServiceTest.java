package com.financetracker.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.context.IContext;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    void rendersAndSendsVerificationAndPasswordResetMessages() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        TemplateEngine templateEngine = mock(TemplateEngine.class);
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(anyString(), any(Context.class))).thenReturn("<p>Message</p>");
        EmailService emailService = new EmailService(mailSender, templateEngine);
        ReflectionTestUtils.setField(emailService, "fromEmail", "finance@example.com");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "https://finance.example.com");

        emailService.sendVerificationEmail("ada@example.com", "Ada", "verify-token");
        emailService.sendPasswordResetEmail("ada@example.com", "Ada", "reset-token");

        verify(templateEngine).process(eq("email/verification"), argThat((IContext context) ->
                context.getVariable("firstName").equals("Ada")
                        && context.getVariable("verificationUrl")
                        .equals("https://finance.example.com/api/v1/auth/verify-email?token=verify-token")));
        verify(templateEngine).process(eq("email/password-reset"), argThat((IContext context) ->
                context.getVariable("firstName").equals("Ada")
                        && context.getVariable("resetUrl")
                        .equals("https://finance.example.com/reset-password?token=reset-token")));
        verify(mailSender, times(2)).send(mimeMessage);
    }

    @Test
    void emailDeliveryFailuresAreContainedByTheAsyncService() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        TemplateEngine templateEngine = mock(TemplateEngine.class);
        when(templateEngine.process(anyString(), any(Context.class))).thenThrow(new IllegalStateException("template down"));
        EmailService emailService = new EmailService(mailSender, templateEngine);
        ReflectionTestUtils.setField(emailService, "fromEmail", "finance@example.com");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "https://finance.example.com");

        assertDoesNotThrow(() ->
                emailService.sendVerificationEmail("ada@example.com", "Ada", "token"));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
