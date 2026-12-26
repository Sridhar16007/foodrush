package com.foodrush.identity.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 100) String fullName,
        Role role) {

    // Records print all fields by default. Never let the password reach a log line.
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", fullName=" + fullName
                + ", role=" + role + ", password=***]";
    }
}
