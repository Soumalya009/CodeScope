package com.codescope.auth;

import com.codescope.user.User;
import java.util.UUID;

public record UserResponse(UUID id, String email, String displayName, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(),
                user.getDisplayName(), user.getRole().name());
    }
}

