package com.alexu.cse223.labyrinth.domain.model.enums;

/**
 * Represent the four legal movement directions in the maze.
 * Each direction is defined as the change in the x and y coordinates.
 */
public enum Direction {
    UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

    // Change in the x and y coordinates
    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    // Getters for the change in x and y coordinates
    public int dx() { return dx; }
    public int dy() { return dy; }
}