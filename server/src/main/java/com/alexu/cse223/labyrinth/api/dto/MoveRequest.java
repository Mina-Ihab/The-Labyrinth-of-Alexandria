package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import jakarta.validation.constraints.NotNull;

public record MoveRequest(
        @NotNull(message = "direction is required") Direction direction
) {}
