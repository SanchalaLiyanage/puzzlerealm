-- Matches findTopByPlayerIdAndStatusInOrderByStartedAtDesc without indexing completed history.
CREATE INDEX idx_game_sessions_player_active_started
    ON game_sessions (player_id, started_at DESC)
    WHERE status IN ('ACTIVE', 'RECOVERY_PENDING');
