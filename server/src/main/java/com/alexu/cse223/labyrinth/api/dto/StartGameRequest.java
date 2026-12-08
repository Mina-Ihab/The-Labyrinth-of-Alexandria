package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StartGameRequest(
        @NotBlank(message = "playerName is required") String playerName,
        @NotBlank(message = "mazeId is required") String mazeId,
        @NotNull(message = "level is required") Level level,
        Long seed
) {}
