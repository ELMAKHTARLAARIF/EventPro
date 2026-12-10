package com.eventpro.dto.authentication;

import com.eventpro.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 150) String email,
        // BCrypt only uses the first 72 bytes, so cap the length
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        // Optional: defaults to CLIENT. Only CLIENT and ORGANISATEUR are accepted.
        Role role
) {
}