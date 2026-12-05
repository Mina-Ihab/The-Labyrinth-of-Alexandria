package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.enums.LifeLossCause;

/**
 * Represents an event of a hero losing a life.
 * @param lifeLossCause the cause of losing the life.
 * @param remainingLives the number of lives remaining after losing a life.
 */
public record LifeLost(LifeLossCause lifeLossCause, int remainingLives)
        implements GameEvent {

    public LifeLost {
        if (remainingLives < 0) {
            throw new IllegalArgumentException("Remaining lives cannot be negative.");
        }
    }
}
