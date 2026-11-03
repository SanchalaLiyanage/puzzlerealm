package com.puzzlerealm.backend.game.service;
import com.puzzlerealm.backend.game.dto.*;
import java.util.UUID;
public interface GameSessionService { GameSessionResponse start(StartGameRequest request); GameSessionResponse get(UUID sessionId); GameSessionResponse active(); GameRoundResponse currentRound(UUID sessionId); void abandon(UUID sessionId); }
