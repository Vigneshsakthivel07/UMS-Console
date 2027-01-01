package com.university.model;

import com.university.enums.UserRole;

public record AccountSession(long userId, String username, UserRole role,
                             boolean active) {
}
