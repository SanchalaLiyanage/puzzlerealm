package com.puzzlerealm.backend.settings.domain;

/**
 * The difficulty the lobby pre-selects. Deliberately its own enum rather than the game module's {@code Difficulty}:
 * settings only stores a preference and must not break if the game engine renames or adds a level.
 */
public enum DifficultyPreference {
    EASY, MEDIUM, HARD
}
