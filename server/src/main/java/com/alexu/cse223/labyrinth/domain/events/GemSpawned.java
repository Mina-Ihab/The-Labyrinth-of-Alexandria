package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Gem;

/**
 * Represents an event of a gem being spawned.
 * @param gem the spawned gem.
 */
public record GemSpawned(Gem gem)
        implements GameEvent {

    public GemSpawned {
        if (gem == null) {
            throw new IllegalArgumentException("Gem cannot be a null object");
        }
    }
}
