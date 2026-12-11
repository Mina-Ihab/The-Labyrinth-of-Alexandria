package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StartGameRequest(
        @NotBlank(message = "playerName is required") String playerName,
        @NotBlank(message = "mazeId is required") String mazeId,
        @NotNull(message = "level is required") Level level,
        Long seed,
        boolean fogOfWar
) {
    /**
     * Creates a request using the normal, fully visible map mode.
     *
     * @param playerName the player's display name
     * @param mazeId the selected maze identifier
     * @param level the selected difficulty
     * @param seed the optional deterministic random seed
     */
    public StartGameRequest(String playerName, String mazeId, Level level, Long seed) {
        this(playerName, mazeId, level, seed, false);
    }
}
