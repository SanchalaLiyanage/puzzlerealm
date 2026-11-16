package com.puzzlerealm.backend.wordscramble.domain;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

/** Picks a dictionary word for a difficulty and permutes its letters (same letters, same frequencies). */
@Component
public class WordScramblePuzzleGenerator {
    private static final int SHUFFLE_ATTEMPTS = 20;

    private final WordDictionary dictionary;
    private final WordScrambleProperties rules;
    private final RandomGenerator random;

    public WordScramblePuzzleGenerator(WordDictionary dictionary, WordScrambleProperties rules,
            RandomGenerator random) {
        this.dictionary = Objects.requireNonNull(dictionary);
        this.rules = Objects.requireNonNull(rules);
        this.random = Objects.requireNonNull(random);
    }

    public WordScramblePuzzle generate(Difficulty difficulty) {
        var tier = rules.forDifficulty(difficulty);
        
        //Selecting a word
        List<String> pool = dictionary.wordsWithLength(tier.minLength(), tier.maxLength());
        if (pool.isEmpty())
            throw new IllegalStateException("No words configured for " + difficulty);
        String answer = pool.get(random.nextInt(pool.size()));
        return new WordScramblePuzzle(answer, scramble(answer), difficulty);
    }

    /** Always returns a permutation of {@code answer} that differs from it. */
    String scramble(String answer) {
        List<Character> letters = new ArrayList<>(answer.length());
        for (char c : answer.toCharArray())
            letters.add(c);
        for (int attempt = 0; attempt < SHUFFLE_ATTEMPTS; attempt++) {
        //This is a Fisher–Yates-style shuffle.
            for (int i = letters.size() - 1; i > 0; i--)
                Collections.swap(letters, i, random.nextInt(i + 1));
            String candidate = join(letters);
            if (!candidate.equals(answer))
                return candidate;
        }
        // Practically unreachable, but guarantees termination: swap the first letter with a different one.
        for (int i = 1; i < letters.size(); i++) {
            if (letters.get(i) != letters.get(0)) {
                Collections.swap(letters, 0, i);
                return join(letters);
            }
        }
        throw new IllegalStateException("Cannot scramble a word with identical letters");
    }

    private static String join(List<Character> letters) {
        StringBuilder sb = new StringBuilder(letters.size());
        letters.forEach(sb::append);
        return sb.toString();
    }
}
