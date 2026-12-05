package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * Represents an event of a hero being teleported through a loophole.
 * @param fromPosition the position before teleportation.
 * @param toPosition the position after teleportation.
 */
public record TeleportedThroughLoophole(Position fromPosition, Position toPosition)
        implements GameEvent {

    public TeleportedThroughLoophole {
        if (fromPosition == null || toPosition == null) {
            throw new IllegalArgumentException("Position cannot be null.");
        }
    }
}
