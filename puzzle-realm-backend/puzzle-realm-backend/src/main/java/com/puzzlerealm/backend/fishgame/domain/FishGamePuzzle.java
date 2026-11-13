package com.puzzlerealm.backend.fishgame.domain;

import java.net.URI;

/** Validated internal representation; it is not a controller response. */
public record FishGamePuzzle(URI questionImage, int fishCount, int chestCount) {
}
