package com.puzzlerealm.backend.codebreak.domain;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class SecretCodeGenerator {
    private final SecureRandom random = new SecureRandom();

    public String generate(int n) {
        StringBuilder b = new StringBuilder();
        while (b.length() < n) {
            char c = (char) ('0' + random.nextInt(10));
            if (b.indexOf(String.valueOf(c)) < 0)
                b.append(c);
        }
        return b.toString();
    }
}
