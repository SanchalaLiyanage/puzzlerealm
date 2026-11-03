package com.puzzlerealm.backend.auth.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
@Entity @Table(name="player_profiles")
public class PlayerProfile {
 private static final Set<String> AVATARS=Set.of("default", "coral", "ocean", "star");
 @Id private UUID id; @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false,unique=true) private User user;
 @Column(nullable=false,length=32) private String displayName; @Column(nullable=false,length=32) private String avatarKey;
 @Column(nullable=false) private int level; @Column(nullable=false) private long experiencePoints; @Column(nullable=false) private Instant createdAt; @Column(nullable=false) private Instant updatedAt;
 protected PlayerProfile() { }
 public PlayerProfile(User user,Instant now) {id=UUID.randomUUID();this.user=user;displayName=user.getUsername();avatarKey="default";level=1;experiencePoints=0;createdAt=now;updatedAt=now;}
 public void updateIdentity(String displayName,String avatarKey,Instant now){if(!AVATARS.contains(avatarKey))throw new IllegalArgumentException("Unsupported avatar key");this.displayName=displayName;this.avatarKey=avatarKey;updatedAt=now;}
 public UUID getId(){return id;} public User getUser(){return user;} public String getDisplayName(){return displayName;} public String getAvatarKey(){return avatarKey;} public int getLevel(){return level;} public long getExperiencePoints(){return experiencePoints;}
}
