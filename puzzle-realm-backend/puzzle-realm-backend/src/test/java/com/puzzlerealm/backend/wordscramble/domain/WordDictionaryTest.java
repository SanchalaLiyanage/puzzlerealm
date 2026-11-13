package com.puzzlerealm.backend.wordscramble.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class WordDictionaryTest {
    @Test
    void bundledDictionaryLoadsAndHasWordsForEveryDifficulty() {
        WordDictionary dictionary = new WordDictionary();
        WordScrambleProperties rules = new WordScrambleProperties(null, null, null);
        for (Difficulty difficulty : Difficulty.values()) {
            var tier = rules.forDifficulty(difficulty);
            assertTrue(dictionary.wordsWithLength(tier.minLength(), tier.maxLength()).size() >= 8,
                    () -> "too few " + difficulty + " words for variety");
        }
    }

    @Test
    void bundledDictionaryHasNoAmbiguousAnagramPairsAndOnlyLowercaseLetters() {
        List<String> all = new WordDictionary().wordsWithLength(3, 12);
        assertEquals(all.size(), all.stream().map(WordDictionaryTest::signature).distinct().count(),
                "two words share the same letters");
        assertTrue(all.stream().allMatch(w -> w.matches("[a-z]{3,12}")));
    }

    @Test
    void rejectsAnagramPairsBecauseASecondValidAnswerWouldExist() {
        var ex = assertThrows(IllegalStateException.class,
                () -> new WordDictionary(List.of("listen", "silent")));
        assertTrue(ex.getMessage().contains("anagrams"));
    }

    @Test
    void rejectsDuplicatesNonLettersTooShortAndSingleLetterWords() {
        assertThrows(IllegalStateException.class, () -> new WordDictionary(List.of("apple", "APPLE")));
        assertThrows(IllegalStateException.class, () -> new WordDictionary(List.of("rock-et")));
        assertThrows(IllegalStateException.class, () -> new WordDictionary(List.of("to")));
        assertThrows(IllegalStateException.class, () -> new WordDictionary(List.of("aaaa")));
    }

    @Test
    void normalisesCaseAndWhitespace() {
        assertEquals(List.of("planet"), new WordDictionary(List.of("  Planet ")).wordsWithLength(3, 12));
    }

    @Test
    void defaultTiersMatchTheProposedGameRules() {
        var rules = new WordScrambleProperties(null, null, null);
        assertEquals(5, rules.easy().maxAttempts());
        assertEquals(120, rules.easy().duration().toSeconds());
        assertEquals(4, rules.medium().maxAttempts());
        assertEquals(90, rules.medium().duration().toSeconds());
        assertEquals(3, rules.hard().maxAttempts());
        assertEquals(60, rules.hard().duration().toSeconds());
        assertEquals(3, rules.easy().minLength());
        assertEquals(9, rules.hard().maxLength());
        assertFalse(rules.easy().maxLength() >= rules.medium().minLength());
    }

    private static String signature(String word) {
        char[] chars = word.toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }
}
