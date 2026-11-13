package com.puzzlerealm.backend.codebreak.domain;

public final class CodebreakGuessEvaluator {
    public CodebreakGuessEvaluation evaluate(String secret, String guess) {
        validate(secret);
        validate(guess);
        if (secret.length() != guess.length())
            throw new IllegalArgumentException("Code lengths must match");
        int exact = 0, misplaced = 0;
        for (int i = 0; i < secret.length(); i++) {
            if (secret.charAt(i) == guess.charAt(i))
                exact++;
            else if (secret.indexOf(guess.charAt(i)) >= 0)
                misplaced++;
        }
        return new CodebreakGuessEvaluation(exact, misplaced);
    }

    private void validate(String code) {
        if (code == null || code.isEmpty())
            throw new IllegalArgumentException("Code is required");
        if (!code.matches("\\d+") || code.chars().distinct().count() != code.length())
            throw new IllegalArgumentException("Code must contain unique digits");
    }
}
