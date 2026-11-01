package com.pomegranate.backend.repository;

import com.pomegranate.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    List<User> findByRole(com.pomegranate.backend.entity.Role role);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
