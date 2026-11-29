package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.Direction;

/**
 * Represent a position inside the maze.
 * @param x coordinate in x-axis (represents the column).
 * @param y coordinate in y-axis (represents the row).
 */
public record Position(int x, int y) {

    /**
     * Return the new position after applying the movement operation.
     * @param d the direction that belong to the Direction Enumeration.
     * @return the new position.
     */
    public Position move(Direction d) {
        return new Position(x + d.dx(), y + d.dy());
    }
}