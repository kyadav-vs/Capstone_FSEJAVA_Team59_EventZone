package com.eventzone.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank(message = "Name is required") @Size(max = 150) String name,
		@NotBlank(message = "Email-ID is required") @Email @Size(max = 254) String email,
		@NotBlank(message = "Password is required") @Size(min = 8, max = 72) String password) {
}
