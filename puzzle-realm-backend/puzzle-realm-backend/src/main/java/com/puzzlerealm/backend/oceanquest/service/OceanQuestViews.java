package com.puzzlerealm.backend.oceanquest.service;

import com.puzzlerealm.backend.oceanquest.config.OceanQuestProperties;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.ChallengeView;
import com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos.RunResponse;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestChallenge;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestRun;
import com.puzzlerealm.backend.oceanquest.service.OceanQuestRunStore.Snapshot;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Component;

/** Maps stored state to the wire contract. This is the single place that decides when a correct answer may be revealed. */
@Component
public class OceanQuestViews {
    private final OceanQuestProperties properties;
    private final Clock clock;

    public OceanQuestViews(OceanQuestProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public ChallengeView challenge(OceanQuestChallenge c) {
        Integer revealed = c.isActive() ? null : c.getExpectedFishCount();
        return new ChallengeView(c.getId(), c.getPosition() + 1, c.getImageUrl(), c.getStatus(),
                c.getMaxAttempts(), c.getAttemptsUsed(),
                c.attemptsRemaining(), c.getIssuedAt(), c.getDeadlineAt(), c.getEarnedPoints(), revealed);
    }

    public RunResponse run(Snapshot snapshot) {
        OceanQuestRun r = snapshot.run();
        OceanQuestChallenge active = snapshot.active();
        List<ChallengeView> results = snapshot.challenges().stream().filter(c -> !c.isActive())
                .map(this::challenge).toList();
        var mission = properties.mission(r.getMissionCode());
        return new RunResponse(r.getId(), r.getMissionCode(), mission.name(), mission.difficulty(),
                r.getStatus(), r.getStatus() == RunStatus.PASSED,
                r.getTotalChallenges(), r.getFinishedChallenges(), r.getCorrectCount(), r.getScore(),
                r.getCurrentStreak(), r.getBestStreak(),
                r.accuracy(), r.getStartedAt(), r.getCompletedAt(), clock.instant(),
                snapshot.needsChallenge(),
                active == null ? null : challenge(active), results);
    }
}
