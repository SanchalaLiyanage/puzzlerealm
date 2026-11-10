package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {
  private final UserRepository users;

  public AccountUserDetailsService(UserRepository users) {
    this.users = users;
  }

  public UserDetails loadUserByUsername(String identifier) {
    String value = identifier.toLowerCase(java.util.Locale.ROOT);
    User user =
        users
            .findByEmail(value)
            .or(() -> users.findByUsername(value))
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    return AuthenticatedUser.of(
        user.getId(),
        user.getEmail(),
        user.getPasswordHash(),
        user.isEnabled(),
        user.getRole().name());
  }
}
