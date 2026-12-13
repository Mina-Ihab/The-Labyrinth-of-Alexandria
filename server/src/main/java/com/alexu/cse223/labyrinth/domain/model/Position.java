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

    /**
     * Returns the number of grid steps between this position and another using Manhattan distance.
     *
     * @param other the position to measure to.
     * @return the sum of the horizontal and vertical coordinate differences.
     */
    public int manhattanDistanceTo(Position other) {
        if (other == null) {
            throw new IllegalArgumentException("Position must not be null.");
        }
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}