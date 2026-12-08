package com.alexu.cse223.labyrinth.api.dto;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

public record MazeDTO(
        String id,
        int width,
        int height,
        CellType[][] cells
) {}
