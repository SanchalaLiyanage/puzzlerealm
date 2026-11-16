package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final PlayerRepository players;

    public AccountUserDetailsService(PlayerRepository players) {
        this.players = players;
    }

    public UserDetails loadUserByUsername(String identifier) {
        String value = identifier.toLowerCase(java.util.Locale.ROOT);
        Player player = players.findByEmail(value).or(() -> players.findByUsername(value))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return AuthenticatedUser.of(player.getUserId(), player.getEmail(), player.getPasswordHash(),
                player.isEnabled(), player.getRole().name());
    }
}
