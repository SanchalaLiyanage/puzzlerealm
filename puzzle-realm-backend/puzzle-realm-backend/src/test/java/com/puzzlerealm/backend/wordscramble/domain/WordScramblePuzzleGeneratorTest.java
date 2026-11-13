package com.puzzlerealm.backend.wordscramble.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WordScramblePuzzleGeneratorTest {
    private static final WordScrambleProperties RULES = new WordScrambleProperties(null, null, null);

    private WordScramblePuzzleGenerator generator(long seed) {
        return new WordScramblePuzzleGenerator(new WordDictionary(), RULES, new Random(seed));
    }

    @Test
    void generatesWordsWithinEachDifficultyLengthRange() {
        var generator = generator(7);
        for (int i = 0; i < 100; i++) {
            assertTrue(between(generator.generate(Difficulty.EASY).answer().length(), 3, 4));
            assertTrue(between(generator.generate(Difficulty.MEDIUM).answer().length(), 5, 6));
            assertTrue(between(generator.generate(Difficulty.HARD).answer().length(), 7, 9));
        }
    }

    @Test
    void everyScrambleIsADifferentPermutationOfTheSameLettersAndFrequencies() {
        WordDictionary dictionary = new WordDictionary();
        for (long seed = 0; seed < 25; seed++) {
            var generator = new WordScramblePuzzleGenerator(dictionary, RULES, new Random(seed));
            for (String word : dictionary.wordsWithLength(3, 12)) {
                String scrambled = generator.scramble(word);
                assertNotEquals(word, scrambled, "scramble equals answer for " + word);
                assertEquals(sorted(word), sorted(scrambled), "letters changed for " + word);
            }
        }
    }

    @Test
    void preservesRepeatedLetters() {
        var generator = new WordScramblePuzzleGenerator(new WordDictionary(List.of("balloon")),
                new WordScrambleProperties(null, null, null), new Random(2));
        String scrambled = generator.generate(Difficulty.HARD).scrambledLetters();
        assertEquals("ablnloo".length(), scrambled.length());
        assertEquals(sorted("balloon"), sorted(scrambled));
        assertEquals(2, scrambled.chars().filter(c -> c == 'l').count());
        assertEquals(2, scrambled.chars().filter(c -> c == 'o').count());
    }

    @Test
    void generationIsDeterministicForTheSameInjectedRandom() {
        assertEquals(generator(42).generate(Difficulty.HARD), generator(42).generate(Difficulty.HARD));
    }

    @Test
    void failsClearlyWhenNoWordFitsADifficulty() {
        var onlyEasy = new WordScramblePuzzleGenerator(new WordDictionary(List.of("cup")), RULES,
                new Random(1));
        assertThrows(IllegalStateException.class, () -> onlyEasy.generate(Difficulty.HARD));
    }

    @Test
    void puzzleRecordDoesNotLeakTheAnswerInItsScrambleField() {
        var puzzle = generator(3).generate(Difficulty.MEDIUM);
        assertNotEquals(puzzle.answer(), puzzle.scrambledLetters());
    }

    private static boolean between(int value, int min, int max) {
        return value >= min && value <= max;
    }

    private static String sorted(String value) {
        char[] chars = value.toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }
}
