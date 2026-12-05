package com.alexu.cse223.labyrinth.domain.events;

/**
 * Represents an event of a gem being collected.
 * @param totalGemCollected the total number of gems collected.
 */
public record GemCollected(int totalGemCollected)
        implements GameEvent {

    public GemCollected {
        if (totalGemCollected < 0) {
            throw new IllegalArgumentException("Gems collected cannot be negative.");
        }
    }
}
