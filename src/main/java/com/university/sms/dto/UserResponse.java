package com.university.sms.dto;

import com.university.sms.model.Role;
import com.university.sms.model.User;

public record UserResponse(Long id, String username, String fullName, String email, Role role, boolean enabled) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.getRole(), u.isEnabled());
    }
}
