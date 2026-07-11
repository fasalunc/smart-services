package com.demo.chatbot.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @Test
    void passwordHashing_roundTrips() {
        AuthService svc = new AuthService(null);
        String hash = svc.hashPassword("s3cret");
        assertNotEquals("s3cret", hash);
        assertTrue(svc.matches("s3cret", hash));
        assertFalse(svc.matches("wrong", hash));
    }
}
