package com.puzzlerealm.backend.wordscramble.domain;
import static org.junit.jupiter.api.Assertions.*;
import com.puzzlerealm.backend.game.domain.Difficulty;
import java.util.*;
import org.junit.jupiter.api.Test;
class WordScramblePuzzleGeneratorTest {
 @Test void generatesWordWithinEachDifficultyRange(){var generator=new WordScramblePuzzleGenerator(new Random(7));assertTrue(generator.generate(Difficulty.EASY).answer().length()>=4&&generator.generate(Difficulty.EASY).answer().length()<=5);assertTrue(generator.generate(Difficulty.MEDIUM).answer().length()>=6&&generator.generate(Difficulty.MEDIUM).answer().length()<=7);assertTrue(generator.generate(Difficulty.HARD).answer().length()>=8&&generator.generate(Difficulty.HARD).answer().length()<=10);}
 @Test void scrambleIsADifferentPermutation(){var puzzle=new WordScramblePuzzleGenerator(Map.of(Difficulty.EASY,List.of("apple")),new Random(1)).generate(Difficulty.EASY);assertNotEquals(puzzle.answer(),puzzle.scrambledLetters());assertEquals(sorted(puzzle.answer()),sorted(puzzle.scrambledLetters()));}
 @Test void preservesRepeatedLetters(){var puzzle=new WordScramblePuzzleGenerator(Map.of(Difficulty.MEDIUM,List.of("banana")),new Random(2)).generate(Difficulty.MEDIUM);assertEquals(sorted("banana"),sorted(puzzle.scrambledLetters()));}
 @Test void generationIsDeterministicForInjectedRandom(){var one=new WordScramblePuzzleGenerator(new Random(42));var two=new WordScramblePuzzleGenerator(new Random(42));assertEquals(one.generate(Difficulty.HARD),two.generate(Difficulty.HARD));}
 @Test void rejectsEmptyOrInvalidPools(){assertThrows(IllegalStateException.class,()->new WordScramblePuzzleGenerator(Map.of(),new Random()).generate(Difficulty.EASY));assertThrows(IllegalArgumentException.class,()->new WordScramblePuzzleGenerator(Map.of(Difficulty.EASY,List.of("toolong")),new Random()).generate(Difficulty.EASY));}
 private String sorted(String value){return value.chars().sorted().collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();}
}
