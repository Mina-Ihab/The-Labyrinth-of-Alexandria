package com.alexu.cse223.labyrinth.domain.model;

import java.util.Arrays;

/**
 * Tracks which maze cells have been discovered for one game session.
 * In fog-of-war mode, cells stay discovered for three accepted turns after
 * they were last in the hero's view.
 */
public final class VisibilityMap {
    private static final int MEMORY_TURNS = 3;
    private static final int CARDINAL_SIGHT_DISTANCE = 2;

    private final int width;
    private final int height;
    private final boolean fogOfWarEnabled;
    private final int[][] lastSeenTurn;

    /**
     * Creates a visibility map with independent discovery history for a session.
     *
     * @param width maze width in cells
     * @param height maze height in cells
     * @param fogOfWarEnabled whether cells outside the hero's view should be hidden
     * @throws IllegalArgumentException if either dimension is not positive
     */
    public VisibilityMap(int width, int height, boolean fogOfWarEnabled) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Visibility map dimensions must be positive.");
        }

        this.width = width;
        this.height = height;
        this.fogOfWarEnabled = fogOfWarEnabled;
        this.lastSeenTurn = new int[height][width];
        for (int[] row : lastSeenTurn) {
            Arrays.fill(row, -1);
        }
    }

    /**
     * Records every cell in the hero's current view as seen on this turn.
     * The view includes the hero's cell, two cells in each cardinal direction,
     * and the four diagonally adjacent cells.
     *
     * @param heroPosition the hero's position after the movement or cell effect
     * @param turn the current accepted game turn
     * @throws IllegalArgumentException if the position is null or outside the maze,
     *                                  or if the turn is negative
     */
    public void update(Position heroPosition, int turn) {
        if (heroPosition == null || heroPosition.x() < 0 || heroPosition.x() >= width
                || heroPosition.y() < 0 || heroPosition.y() >= height) {
            throw new IllegalArgumentException("Hero position must be inside the visibility map.");
        }
        if (turn < 0) {
            throw new IllegalArgumentException("Turn cannot be negative.");
        }
        if (!fogOfWarEnabled) {
            return;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (isInView(heroPosition, x, y)) {
                    lastSeenTurn[y][x] = turn;
                }
            }
        }
    }

    /**
     * Returns a fresh row-major matrix indicating which cells are currently known.
     *
     * @param currentTurn the current accepted game turn
     * @return {@code true} for a discovered cell and {@code false} for a fogged cell
     * @throws IllegalArgumentException if the turn is negative
     */
    public boolean[][] discoveredCells(int currentTurn) {
        if (currentTurn < 0) {
            throw new IllegalArgumentException("Turn cannot be negative.");
        }

        boolean[][] discovered = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int lastSeen = lastSeenTurn[y][x];
                discovered[y][x] = !fogOfWarEnabled
                        || (lastSeen >= 0 && currentTurn - lastSeen <= MEMORY_TURNS);
            }
        }
        return discovered;
    }

    /**
     * Reports whether this session was created with fog of war enabled.
     *
     * @return {@code true} when fog of war is enabled
     */
    public boolean isFogOfWarEnabled() {
        return fogOfWarEnabled;
    }

    private boolean isInView(Position heroPosition, int x, int y) {
        int dx = Math.abs(x - heroPosition.x());
        int dy = Math.abs(y - heroPosition.y());
        return (dx == 0 && dy <= CARDINAL_SIGHT_DISTANCE)
                || (dy == 0 && dx <= CARDINAL_SIGHT_DISTANCE)
                || (dx == 1 && dy == 1);
    }
}
