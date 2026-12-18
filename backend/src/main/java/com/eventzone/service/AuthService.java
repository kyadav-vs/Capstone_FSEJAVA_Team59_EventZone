package com.eventzone.service;

import org.springframework.security.oauth2.jwt.Jwt;

import com.eventzone.dto.LoginResponse;
import com.eventzone.dto.RegisterRequest;

public interface AuthService {

	void registerUser(RegisterRequest request);

	LoginResponse login(String email, String password);

	void logout(Jwt jwt);

}
