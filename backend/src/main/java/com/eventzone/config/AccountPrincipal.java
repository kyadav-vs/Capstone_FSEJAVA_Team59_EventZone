package com.eventzone.config;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class AccountPrincipal extends User {
	
    private final UUID id;

    AccountPrincipal(UUID id, String email, String passwordHash, String role) {
        super(email, passwordHash, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        this.id = id;
    }

    UUID id() {
        return id;
    }
}
