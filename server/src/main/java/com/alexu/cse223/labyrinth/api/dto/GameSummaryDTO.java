package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

public record GameSummaryDTO(
        String gameId,
        String playerName,
        String mazeId,
        Level level,
        GameStatus status,
        int turn,
        int lives,
        int gems
) {}
