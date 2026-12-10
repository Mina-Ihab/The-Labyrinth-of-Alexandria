package com.alexu.cse223.labyrinth.api.dto;

import java.util.List;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

/**
 * REST response DTO representing the full board and session state of a game.
 */
public record GameStateDTO(
        String gameId,
        String mazeId,
        GameStatus status,
        Level level,
        int lives,
        int turn,
        int gems,
        long elapsedSeconds,
        int score,
        long seed,
        Position hero,
        List<Position> enemies,
        List<Position> gemsOnBoard,
        List<String> events
) {
    /**
     * Convenience constructor defaulting {@code elapsedSeconds} and {@code score} to zero
     * for callers or tests that do not specify them.
     */
    public GameStateDTO(
            String gameId,
            String mazeId,
            GameStatus status,
            Level level,
            int lives,
            int turn,
            int gems,
            long seed,
            Position hero,
            List<Position> enemies,
            List<Position> gemsOnBoard,
            List<String> events
    ) {
        this(gameId, mazeId, status, level, lives, turn, gems, 0L, 0, seed, hero, enemies, gemsOnBoard, events);
    }
}
