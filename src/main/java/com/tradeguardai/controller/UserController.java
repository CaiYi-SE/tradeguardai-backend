package com.tradeguardai.controller;

import com.tradeguardai.entity.User;
import com.tradeguardai.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<User> viewUserAccounts() {
        return userService.viewUserAccounts();
    }

    @PostMapping
    public ResponseEntity<?> createUserAccount(@RequestBody User user) {
        try {
            User savedUser = userService.createUserAccount(user);
            return ResponseEntity.ok(savedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PatchMapping("/{userId}/toggle-status")
    public ResponseEntity<User> deactivateUserAccount(@PathVariable String userId) {
        return ResponseEntity.ok(userService.deactivateUserAccount(userId));
    }

    @PatchMapping("/{userId}/profile")
    public ResponseEntity<?> updateProfile(
            @PathVariable String userId,
            @RequestBody Map<String, String> body) {
        try {
            User updated = userService.updateProfile(
                    userId,
                    body.get("fullName"),
                    body.get("email")
            );
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PatchMapping("/{userId}/password")
    public ResponseEntity<?> changePassword(
            @PathVariable String userId,
            @RequestBody Map<String, String> body) {
        try {
            boolean success = userService.changePassword(
                    userId,
                    body.get("oldPassword"),
                    body.get("newPassword")
            );
            return ResponseEntity.ok(Map.of(
                    "success", success,
                    "message", "Password updated successfully"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/{userId}/verify-password")
    public ResponseEntity<?> verifyPassword(
            @PathVariable String userId,
            @RequestBody Map<String, String> body) {
        boolean matches = userService.verifyPassword(userId, body.get("oldPassword"));
        if (!matches) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Current password is not the same as the previous password."
            ));
        }
        return ResponseEntity.ok(Map.of("valid", true));
    }
}