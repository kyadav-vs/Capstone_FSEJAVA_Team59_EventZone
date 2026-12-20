package com.eventzone.service;

import org.springframework.security.oauth2.jwt.Jwt;

import com.eventzone.dto.LoginRequest;
import com.eventzone.dto.LoginResponse;
import com.eventzone.dto.RegisterRequest;

import jakarta.validation.Valid;

public interface AuthService {

	void registerUser(@Valid RegisterRequest request);

	LoginResponse login(LoginRequest loginrequest);

	void logout(Jwt jwt);

}
