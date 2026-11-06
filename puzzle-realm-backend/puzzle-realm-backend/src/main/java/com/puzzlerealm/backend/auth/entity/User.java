package com.puzzlerealm.backend.auth.entity;
import com.puzzlerealm.backend.auth.domain.Role;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="users")
public class User {
 @Id private UUID id; @Column(nullable=false, length=254) private String email; @Column(nullable=false,length=32) private String username;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash; @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
 @Column(nullable=false) private boolean enabled; @Column(nullable=false) private Instant createdAt; @Column(nullable=false) private Instant updatedAt;
 protected User() { }
 public User(String email,String username,String passwordHash,Instant now) { id=UUID.randomUUID();this.email=email;this.username=username;this.passwordHash=passwordHash;role=Role.PLAYER;enabled=true;createdAt=now;updatedAt=now; }
 /** Replaces the stored bcrypt hash; the caller has already verified the current password. */
 public void changePasswordHash(String newHash,Instant now){this.passwordHash=newHash;this.updatedAt=now;}
 public UUID getId(){return id;} public String getEmail(){return email;} public String getUsername(){return username;} public String getPasswordHash(){return passwordHash;} public Role getRole(){return role;} public boolean isEnabled(){return enabled;}
}
