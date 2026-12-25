package com.tradeguardai.controller;

import com.tradeguardai.entity.User;
import com.tradeguardai.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // GET http://localhost:8080/api/users
    @GetMapping
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    // POST http://localhost:8080/api/users
    @PostMapping
    public ResponseEntity<User> registerUser(@RequestBody User user) {
        return ResponseEntity.ok(userService.registerUser(user));
    }

    // PATCH http://localhost:8080/api/users/U002/toggle-status
    @PatchMapping("/{userId}/toggle-status")
    public ResponseEntity<User> toggleStatus(@PathVariable String userId) {
        return ResponseEntity.ok(userService.toggleStatus(userId));
    }
}
