package com.puzzlerealm.backend.codebreak.domain;
import static org.junit.jupiter.api.Assertions.*; import org.junit.jupiter.api.Test;
class CodebreakGuessEvaluatorTest { private final CodebreakGuessEvaluator evaluator=new CodebreakGuessEvaluator();
@Test void evaluatesCorrectGuess(){assertEquals(new CodebreakGuessEvaluation(3,0),evaluator.evaluate("482","482"));}
@Test void evaluatesIncorrectGuess(){assertEquals(new CodebreakGuessEvaluation(0,0),evaluator.evaluate("482","357"));}
@Test void evaluatesMixedExactAndMisplacedMatches(){assertEquals(new CodebreakGuessEvaluation(2,2),evaluator.evaluate("4821","4128"));}
@Test void preservesLeadingZeros(){assertEquals(new CodebreakGuessEvaluation(0,3),evaluator.evaluate("012","201"));}
@Test void rejectsInvalidCodes(){assertAll(()->assertThrows(IllegalArgumentException.class,()->evaluator.evaluate("112","123")),()->assertThrows(IllegalArgumentException.class,()->evaluator.evaluate("12a","123")),()->assertThrows(IllegalArgumentException.class,()->evaluator.evaluate("12","123")),()->assertThrows(IllegalArgumentException.class,()->evaluator.evaluate(null,"123")),()->assertThrows(IllegalArgumentException.class,()->evaluator.evaluate("123",null)));}}
