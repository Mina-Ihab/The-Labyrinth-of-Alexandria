package com.alexu.cse223.labyrinth.api.dto;

/**
 * Carries both views Angular needs after a move, avoiding a separate HUD request.
 */
public record MoveResponseDTO(
        GameStateDTO gameState,
        HudDTO hud
) {}
