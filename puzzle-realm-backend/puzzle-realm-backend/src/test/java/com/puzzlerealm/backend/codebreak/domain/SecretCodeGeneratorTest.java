package com.puzzlerealm.backend.codebreak.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SecretCodeGeneratorTest {
    private final SecretCodeGenerator generator = new SecretCodeGenerator();

    @Test
    void generatesRequestedLengthOfUniqueDigits() {
        for (int length : new int[] { 3, 4, 5 }) {
            for (int i = 0; i < 500; i++) {
                String code = generator.generate(length);
                assertEquals(length, code.length());
                assertTrue(code.matches("\\d+"), code);
                assertEquals(length, code.chars().distinct().count(), "digits must be unique: " + code);
            }
        }
    }

    @Test
    void leadingZerosAreAllowed() {
        assertTrue(IntStream.range(0, 3000).mapToObj(i -> generator.generate(4))
                .anyMatch(code -> code.startsWith("0")));
    }

    @Test
    void codesVaryBetweenCalls() {
        assertTrue(IntStream.range(0, 50).mapToObj(i -> generator.generate(5)).distinct().count() > 1);
    }
}
