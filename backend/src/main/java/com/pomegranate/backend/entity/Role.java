package com.pomegranate.backend.entity;

public enum Role {
    ROLE_FARMER,
    ROLE_EXPERT,
    ROLE_ADMIN;

    public static Role fromString(String role) {
        if (role == null) return ROLE_FARMER;
        String clean = role.trim().toUpperCase();
        if (!clean.startsWith("ROLE_")) {
            clean = "ROLE_" + clean;
        }
        for (Role r : values()) {
            if (r.name().equalsIgnoreCase(clean)) {
                return r;
            }
        }
        return ROLE_FARMER;
    }
}
