package com.tradeguardai.service;

import com.tradeguardai.entity.User;
import com.tradeguardai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // ================= User Class Methods =================

    // + login(userId: String, password: String): boolean
    public User login(String userId, String password) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Invalid User ID or password"));

        // Verify plain password against BCrypt hash in database
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid User ID or password");
        }

        if (!"Active".equalsIgnoreCase(user.getAccountStatus())) {
            throw new RuntimeException("Account is deactivated");
        }

        return user;
    }

    // + logout(): void
    public void logout(String userId) {
        // Handled on client side by clearing localStorage/session
    }

    // ================= Admin Class Methods =================

    // + createUserAccount(user: User): User
    public User createUserAccount(User user) {
        String email = user.getEmail() == null ? "" : user.getEmail().trim().toLowerCase();

        // Only allow gmail.com, hotmail.com, or yahoo.com
        if (!email.matches("^[^\\s@]+@(gmail|hotmail|yahoo)\\.com$")) {
            throw new RuntimeException("Email must end with @gmail.com, @hotmail.com, or @yahoo.com");
        }
        user.setEmail(email);

        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }

        if (user.getUserId() == null || user.getUserId().isBlank()) {
            user.setUserId(generateNextUserId());
        }

        if (user.getAccountStatus() == null || user.getAccountStatus().isBlank()) {
            user.setAccountStatus("Active");
        }

        // Hash the password before saving to MySQL
        String hashedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(hashedPassword);

        return userRepository.save(user);
    }

    // + deactivateUserAccount(userId: String): void
    public User deactivateUserAccount(String userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));

        String nextStatus = "Active".equalsIgnoreCase(user.getAccountStatus())
            ? "Inactive"
            : "Active";
        user.setAccountStatus(nextStatus);
        return userRepository.save(user);
    }

    // + viewUserAccounts(): List<User>
    public List<User> viewUserAccounts() {
        return userRepository.findAll();
    }

    // + updateProfile(fullName: String, email: String): void
    public User updateProfile(String userId, String fullName, String email) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (!cleanEmail.matches("^[^\\s@]+@(gmail|hotmail|yahoo)\\.com$")) {
            throw new RuntimeException("Email must end with @gmail.com, @hotmail.com, or @yahoo.com");
        }

        if (!cleanEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(cleanEmail)) {
            throw new RuntimeException("Email already exists");
        }

        user.setEmail(cleanEmail);
        return userRepository.save(user);
    }

    // + changePassword(oldPassword: String, newPassword: String): boolean
    public boolean changePassword(String userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new RuntimeException("New password cannot be empty");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return true;
    }

    public boolean verifyPassword(String userId, String oldPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return oldPassword != null && passwordEncoder.matches(oldPassword, user.getPassword());
    }

    // ================= Helper Method =================

    private String generateNextUserId() {
        return userRepository.findTopByOrderByUserIdDesc()
            .map(lastUser -> {
                String lastId = lastUser.getUserId(); // e.g. "U007"
                int num = Integer.parseInt(lastId.substring(1));
                return String.format("U%03d", num + 1); // returns "U008"
            })
            .orElse("U001");
    }
}