package com.puzzlerealm.backend.wordscramble.domain;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Validated, server-side-only word list. Validation is fail-fast so a bad dictionary entry stops the
 * application at start-up instead of producing an unsolvable or ambiguous puzzle at game time.
 */
@Component
public class WordDictionary {
    static final String RESOURCE = "wordscramble/words.txt";
    static final int MIN_LENGTH = 3;
    static final int MAX_LENGTH = 12;

    private final List<String> words;

    public WordDictionary() {
        this(load());
    }

    public WordDictionary(List<String> candidates) {
        this.words = List.copyOf(validate(candidates));
    }

    /** Words whose length is within {@code [minLength, maxLength]}, in dictionary order. */
    public List<String> wordsWithLength(int minLength, int maxLength) {
        return words.stream().filter(w -> w.length() >= minLength && w.length() <= maxLength).toList();
    }

    public int size() {
        return words.size();
    }

    static List<String> validate(List<String> candidates) {
        List<String> normalized = new ArrayList<>(candidates.size());
        Set<String> seen = new HashSet<>();
        Map<String, String> byLetters = new HashMap<>();
        for (String raw : candidates) {
            String word = raw.trim().toLowerCase(Locale.ROOT);
            if (!word.matches("[a-z]+"))
                throw new IllegalStateException("Dictionary word must contain only letters: " + raw);
            if (word.length() < MIN_LENGTH || word.length() > MAX_LENGTH)
                throw new IllegalStateException("Dictionary word has unsupported length: " + word);
            if (word.chars().distinct().count() < 2)
                throw new IllegalStateException("Dictionary word needs two distinct letters: " + word);
            if (!seen.add(word))
                throw new IllegalStateException("Duplicate dictionary word: " + word);
            String clash = byLetters.putIfAbsent(signature(word), word);
            if (clash != null)
                throw new IllegalStateException(
                        "Ambiguous dictionary words (anagrams): " + clash + " / " + word);
            normalized.add(word);
        }
        return normalized;
    }

    private static String signature(String word) {
        char[] letters = word.toCharArray();
        Arrays.sort(letters);
        return new String(letters);
    }

    private static List<String> load() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(RESOURCE).getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines().map(String::trim).filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .toList();
        } catch (IOException ex) {
            throw new UncheckedIOException("Unable to read " + RESOURCE, ex);
        }
    }
}
