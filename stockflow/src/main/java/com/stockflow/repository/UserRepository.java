package com.stockflow.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stockflow.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
