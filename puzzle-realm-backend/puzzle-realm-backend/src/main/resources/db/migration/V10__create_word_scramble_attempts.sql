CREATE TABLE word_scramble_attempts (
  id UUID PRIMARY KEY,
  round_id UUID NOT NULL REFERENCES game_rounds(id),
  request_id UUID NOT NULL,
  submitted_answer VARCHAR(32) NOT NULL,
  correct BOOLEAN NOT NULL,
  attempt_number INTEGER NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  CONSTRAINT uk_word_scramble_attempt_round_request UNIQUE(round_id, request_id),
  CONSTRAINT uk_word_scramble_attempt_round_number UNIQUE(round_id, attempt_number)
);
CREATE INDEX idx_word_scramble_attempts_round ON word_scramble_attempts(round_id);
