package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * Represents an event of an enemy that has been moved.
 * @param oldPosition the previous position of the enemy.
 * @param newPosition the new position of the enemy.
 */
public record EnemyMoved(Position oldPosition, Position newPosition)
        implements GameEvent {

    public EnemyMoved {
        if (oldPosition == null || newPosition == null) {
            throw new IllegalArgumentException("Position cannot be null.");
        }
    }
}
