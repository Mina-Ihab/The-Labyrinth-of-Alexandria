package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

public record HudDTO(
        int lives,
        Position position,
        int turn,
        double bearing,
        int gems,
        Level level
) {}
