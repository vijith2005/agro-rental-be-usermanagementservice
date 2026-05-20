package com.agroconnect.usermanagement.security;

public record TokenUser(
        Long userId,
        String email,
        String role
) {
}

