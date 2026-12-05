package com.plugins.auth;

import java.util.UUID;

public record AccountRecord(
        UUID uuid,
        String username,
        String passwordHash
) {
}
