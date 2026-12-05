package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;

/**
 * Represents an event indicating that the game has ended.
 * @param gameStatus the final status of the game (WON or LOST).
 */
public record GameEnded(GameStatus gameStatus)
        implements GameEvent {

    public GameEnded {
        if (gameStatus == null) {
            throw new IllegalArgumentException("Game status cannot be null.");
        }

        if (gameStatus == GameStatus.PLAYING) {
            throw new IllegalArgumentException("PLAYING is not an end for the game.");
        }
    }
}
