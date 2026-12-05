package com.alexu.cse223.labyrinth.domain.events;

/**
 * Represents an observer that listens to game events.
 */
public interface GameEventObserver {
    /**
     * Handles a game event received by the observer.
     * @param event the game event received by the observer.
     */
    void onEvent(GameEvent event);
}
