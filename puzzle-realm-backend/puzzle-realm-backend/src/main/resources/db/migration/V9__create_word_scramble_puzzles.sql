CREATE TABLE word_scramble_puzzles (
  id UUID PRIMARY KEY,
  game_round_id UUID NOT NULL UNIQUE REFERENCES game_rounds(id),
  answer VARCHAR(32) NOT NULL,
  scrambled_letters VARCHAR(32) NOT NULL,
  difficulty VARCHAR(16) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_word_scramble_puzzles_round ON word_scramble_puzzles(game_round_id);
