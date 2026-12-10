package com.tezzar.security.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, String userId, String role) { }
