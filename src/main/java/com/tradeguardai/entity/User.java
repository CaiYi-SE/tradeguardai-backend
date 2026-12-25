package com.tradeguardai.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @Column(name = "user_id", length = 20)
    private String userId; // 例如: U001, U002

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Column(name = "role", nullable = false)
    private String role; // "System Administrator", "CDE", "CCM"

    @Column(name = "account_status", nullable = false)
    private String accountStatus; // "Active", "Inactive"
}
