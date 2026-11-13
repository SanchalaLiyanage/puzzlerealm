package com.puzzlerealm.backend.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.puzzlerealm.backend.fishgame.config.FishGameApiProperties;
import com.puzzlerealm.backend.fishrescue.config.RecoveryRewardProperties;
import java.util.random.RandomGenerator;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({ FishGameApiProperties.class, RecoveryRewardProperties.class,
        com.puzzlerealm.backend.oceanquest.config.OceanQuestProperties.class,
        com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties.class })
public class ClockConfig {
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    RandomGenerator wordScrambleRandom() {
        return RandomGenerator.getDefault();
    }
}
