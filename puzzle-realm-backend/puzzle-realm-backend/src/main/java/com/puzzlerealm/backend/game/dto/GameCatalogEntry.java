package com.puzzlerealm.backend.game.dto;

import com.puzzlerealm.backend.game.domain.*;
import java.util.*;

public record GameCatalogEntry(GameType gameType, String name, String description,
        List<Difficulty> availableDifficulties, List<String> supportedFeatures) {
}
