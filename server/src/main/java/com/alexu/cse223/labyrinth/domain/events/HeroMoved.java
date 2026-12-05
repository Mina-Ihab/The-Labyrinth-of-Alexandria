package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * Represents an event of a hero that has been moved.
 * @param oldPosition the previous position of the hero.
 * @param newPosition the new position of the hero.
 */
public record HeroMoved(Position oldPosition, Position newPosition)
        implements GameEvent {

    public HeroMoved {
        if (oldPosition == null || newPosition == null) {
            throw new IllegalArgumentException("Position cannot be null.");
        }
    }
}
