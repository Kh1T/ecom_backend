package com.ecommerce.ecom_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Development stand-in for an email delivery integration. Replace with a real
 * mail sender (e.g. spring-boot-starter-mail) before production use.
 */
@Component
public class LoggingPasswordResetTokenSender implements PasswordResetTokenSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingPasswordResetTokenSender.class);

    @Override
    public void send(String email, String token) {
        log.info("Password reset token for {}: {}", email, token);
    }
}
