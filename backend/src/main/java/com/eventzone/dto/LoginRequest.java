package com.eventzone.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@NotBlank(message = "Email-Id is required") @Email @Size(max = 254) String email,
		@NotBlank(message = "Password is required") @Size(min = 8, max = 72) String password_hash,
		@NotBlank(message = "Role is required") @Size(max = 20) String role) {
}