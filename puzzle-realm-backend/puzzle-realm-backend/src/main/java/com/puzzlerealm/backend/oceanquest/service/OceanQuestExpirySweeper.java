package com.puzzlerealm.backend.oceanquest.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically records timeouts for players who left mid-challenge; the same transition also runs lazily on access. */
@Component
public class OceanQuestExpirySweeper {
    private static final Logger log = LoggerFactory.getLogger(OceanQuestExpirySweeper.class);
    private final OceanQuestRunStore store;

    public OceanQuestExpirySweeper(OceanQuestRunStore store) {
        this.store = store;
    }

    @Scheduled(fixedDelayString = "${app.ocean-quest.sweep-delay:PT30S}")
    public void sweep() {
        try {
            int closed = store.sweepExpired(50);
            if (closed > 0)
                log.info("ocean_quest_sweep closed={}", closed);
        } catch (RuntimeException ex) {
            log.warn("ocean_quest_sweep failed", ex);
        }
    }
}
