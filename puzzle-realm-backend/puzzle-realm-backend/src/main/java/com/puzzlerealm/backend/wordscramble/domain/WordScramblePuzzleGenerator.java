package com.puzzlerealm.backend.wordscramble.domain;
import com.puzzlerealm.backend.game.domain.Difficulty;
import java.util.*;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
@Component public class WordScramblePuzzleGenerator {
 private final Map<Difficulty,List<String>> words; private final RandomGenerator random;
 @Autowired public WordScramblePuzzleGenerator(RandomGenerator random){this(defaultWords(),random);}
 WordScramblePuzzleGenerator(Map<Difficulty,List<String>> words,RandomGenerator random){this.words=Map.copyOf(words);this.random=Objects.requireNonNull(random);}
 public WordScramblePuzzle generate(Difficulty difficulty){List<String> pool=words.get(difficulty);if(pool==null||pool.isEmpty())throw new IllegalStateException("No words configured for " + difficulty);String answer=pool.get(random.nextInt(pool.size())).toLowerCase(Locale.ROOT);validate(answer,difficulty);return new WordScramblePuzzle(answer,scramble(answer),difficulty);}
 private String scramble(String answer){var chars=new ArrayList<Character>();for(char c:answer.toCharArray())chars.add(c);for(int i=chars.size()-1;i>0;i--){int j=random.nextInt(i+1);Collections.swap(chars,i,j);}StringBuilder result=new StringBuilder(chars.size());chars.forEach(result::append);if(!result.toString().equals(answer))return result.toString();for(int i=1;i<chars.size();i++)if(chars.get(i)!=chars.get(0)){Collections.swap(chars,0,i);result.setLength(0);chars.forEach(result::append);return result.toString();}throw new IllegalStateException("Cannot scramble a word with identical letters");}
 private static void validate(String word,Difficulty d){if(!word.matches("[a-z]+"))throw new IllegalArgumentException("Words must be lowercase alphabetic");int min=switch(d){case EASY->4;case MEDIUM->6;case HARD->8;};int max=switch(d){case EASY->5;case MEDIUM->7;case HARD->10;};if(word.length()<min||word.length()>max)throw new IllegalArgumentException("Word length does not match " + d);}
 private static Map<Difficulty,List<String>> defaultWords(){return Map.of(Difficulty.EASY,List.of("pear","apple","water","stone"),Difficulty.MEDIUM,List.of("banana","planet","balloon","harvest"),Difficulty.HARD,List.of("committee","butterfly","landscape","pineapple"));}
}
