package com.alexu.cse223.labyrinth.domain.events;

/**
 * Represents an event of a gem being collected.
 * @param totalGemCollected the total number of gems collected.
 * @param remainingLives the hero's remaining lives after collecting the gem.
 */
public record GemCollected(int totalGemCollected, int remainingLives)
        implements GameEvent {

    public GemCollected {
        if (totalGemCollected < 0) {
            throw new IllegalArgumentException("Gems collected cannot be negative.");
        }
        if (remainingLives < 0) {
            throw new IllegalArgumentException("Remaining lives cannot be negative.");
        }
    }
}
