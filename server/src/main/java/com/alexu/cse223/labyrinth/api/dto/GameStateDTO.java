package com.alexu.cse223.labyrinth.api.dto;

import java.util.List;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

public record GameStateDTO(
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
) {}
