package com.ecommerce.ecom_backend.service;

public interface PasswordResetTokenSender {

    void send(String email, String token);
}
