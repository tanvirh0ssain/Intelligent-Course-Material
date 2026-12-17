package com.courseqa.security;

import com.courseqa.domain.UserRole;

public record AuthPrincipal(Long id, String username, String role) {

    public boolean isAdmin() {
        return UserRole.ADMIN.name().equals(role);
    }

    public boolean isInstructorOrAdmin() {
        return UserRole.INSTRUCTOR.name().equals(role) || isAdmin();
    }
}
