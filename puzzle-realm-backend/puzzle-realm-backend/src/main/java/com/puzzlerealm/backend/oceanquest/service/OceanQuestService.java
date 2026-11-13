package com.puzzlerealm.backend.oceanquest.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.RunResponse;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.SubmitRequest;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.SubmitResponse;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Orchestrates a mission. Deliberately not transactional: the Fish API call sits between two short store
 * transactions so no database transaction or lock is open while waiting on the provider.
 */
@Service
public class OceanQuestService {
    private final OceanQuestRunStore store;
    private final OceanQuestViews views;
    private final FishGameApiClient fishApi;
    private final PlayerProfileRepository profiles;
    private final CurrentUserProvider current;

    public OceanQuestService(OceanQuestRunStore store, OceanQuestViews views, FishGameApiClient fishApi,
            PlayerProfileRepository profiles, CurrentUserProvider current) {
        this.store = store;
        this.views = views;
        this.fishApi = fishApi;
        this.profiles = profiles;
        this.current = current;
    }

    public RunResponse start(String missionCode) {
        UUID player = playerId();
        try {
            return views.run(store.startOrResume(player, missionCode));
        } catch (DataIntegrityViolationException race) {
            // A concurrent start won the one-active-run-per-mission constraint; resume that run.
            return views.run(store.startOrResume(player, missionCode));
        }
    }

    public RunResponse get(UUID runId) {
        return views.run(store.prepare(playerId(), runId));
    }

    /** Returns the run with its current challenge, fetching a new picture from the Fish API only when one is needed. */
    public RunResponse ensureChallenge(UUID runId) {
        UUID player = playerId();
        var snapshot = store.prepare(player, runId);
        if (snapshot.needsChallenge()) {
            if (TransactionSynchronizationManager.isActualTransactionActive())
                throw new IllegalStateException("Fish API call must not run inside a transaction");
            var puzzle = fishApi.retrievePuzzle();
            snapshot = store.issue(player, runId, puzzle);
        }
        return views.run(snapshot);
    }

    public SubmitResponse submit(UUID runId, UUID challengeId, SubmitRequest request) {
        var outcome = store.submit(playerId(), runId, challengeId, request.requestId(), request.fishCount());
        var challenge = outcome.challenge();
        boolean closed = !challenge.isActive();
        return new SubmitResponse(outcome.correct(), challenge.getStatus(), challenge.attemptsRemaining(),
                outcome.pointsEarned(), outcome.breakdown(),
                closed ? challenge.getExpectedFishCount() : null, views.run(outcome.snapshot()));
    }

    public RunResponse abandon(UUID runId) {
        return views.run(store.abandon(playerId(), runId));
    }

    UUID playerId() {
        return profiles.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found")).getId();
    }
}
