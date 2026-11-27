package com.kwiq.auth;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity @Table(name="users")
public class User {
  @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
  @Column(nullable=false, unique=true) private String email;
  @Column(nullable=false) private String passwordHash;
  @Column(nullable=false) private String name;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
  private boolean suspended;
  private String phone;
  private final Instant createdAt = Instant.now();
  public UUID getId(){return id;} public String getEmail(){return email;} public void setEmail(String v){email=v;}
  public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){passwordHash=v;}
  public String getName(){return name;} public void setName(String v){name=v;}
  public Role getRole(){return role;} public void setRole(Role v){role=v;}
  public boolean isSuspended(){return suspended;} public void setSuspended(boolean v){suspended=v;}
  public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
  public java.time.Instant getCreatedAt() { return createdAt; }
}
