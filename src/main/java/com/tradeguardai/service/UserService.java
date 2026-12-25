package com.tradeguardai.service;

import com.tradeguardai.entity.User;
import com.tradeguardai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    // 1. 获取所有用户
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // 2. 注册新用户
    public User registerUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        if (user.getAccountStatus() == null) {
            user.setAccountStatus("Active");
        }
        return userRepository.save(user);
    }

    // 3. 切换 Active / Inactive 状态
    public User toggleStatus(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        String nextStatus = "Active".equals(user.getAccountStatus()) ? "Inactive" : "Active";
        user.setAccountStatus(nextStatus);
        return userRepository.save(user);
    }

    // 4. 简单登录校验（后续可加上 BCrypt 加密 + JWT）
    public User login(String userId, String password) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Invalid User ID or password"));
        if (!user.getPassword().equals(password)) {
            throw new RuntimeException("Invalid User ID or password");
        }
        if (!"Active".equals(user.getAccountStatus())) {
            throw new RuntimeException("Account is deactivated");
        }
        return user;
    }
}
