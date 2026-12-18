package com.eventzone.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eventzone.entity.User;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
}
