package com.tradeguardai.repository;

import com.tradeguardai.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUserId(String userId);
    boolean existsByEmail(String email);
    Optional<User> findTopByOrderByUserIdDesc();
}
