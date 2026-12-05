package com.chubb.claims.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "userdetails")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    /** V2: CLAIMANT (customer), OFFICER (claims staff) or MANAGER. Column default is CLAIMANT. */
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 10)
    private Role role = Role.CLAIMANT;

    protected UserAccount() { }

    public UserAccount(String username, String passwordHash, String fullName, String email) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.email = email;
    }

    public UserAccount(String username, String passwordHash, String fullName, String email, Role role) {
        this(username, passwordHash, fullName, email);
        this.role = role;
    }

    @PrePersist
    void onCreate() { if (createdOn == null) { createdOn = LocalDateTime.now(); } }

    public Long getUserId() 
    { 
    	return userId; 
    }
    public String getUsername() 
    { 
    	return username;
    }
    public String getPasswordHash() 
    {
    	return passwordHash; 
    }
    public String getFullName()
    { 
    	return fullName; 
    }
    public String getEmail() 
    { 
    	return email; 
    }
    public Role getRole() 
    {
    	return role;
    }
}
