package com.eaoptimizer.backend.dto.auth;

import com.eaoptimizer.backend.enums.Role;

/**
 * Returned after successful login/register. Intentionally excludes
 * password (never leaves the server).
 */
public record AuthResponse(
        String token,
        Long userId,
        String name,
        String email,
        Role role,
        String department,
        Integer semester
) {
}
