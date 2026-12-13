package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

/**
 * Represents a patrolling guardian (enemy) in the labyrinth, holding its current grid position
 * and enforcing which cell types an enemy is allowed to enter.
 */
public class Enemy {
    public static final int MIN_SPAWN_DISTANCE_FROM_ENTRANCE = 5;

    private Position position;
    private final Position startingPos;

    /**
     * Construct the enemy, with its starter position.
     * @param enemyPos the starter position of the enemy.
     * @throws IllegalArgumentException when the position is null value.
     */
    public Enemy(Position enemyPos) {
        if (enemyPos == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.startingPos = enemyPos;
        this.position = enemyPos;
    }

    /**
     * @return the enemy's position.
     */
    public Position getPosition() {
        return this.position;
    }

    /**
     * @return the enemy's starting position
     */
    public Position getStartingPos() {return this.startingPos;}

    /**
     * Checks whether a spawn position is at least five Manhattan steps from the entrance.
     */
    public static boolean isSafeSpawnPosition(Position position, Position entrance) {
        return position != null
                && entrance != null
                && position.manhattanDistanceTo(entrance) >= MIN_SPAWN_DISTANCE_FROM_ENTRANCE;
    }

    /**
     * @param position the starter position of the enemy.
     * @throws IllegalArgumentException when the position is null value.
     */
    public void setPosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.position = position;
    }

    /**
     * Checks whether an enemy is legally allowed to enter a cell of the given type.
     * Per Section 2.3 of the specification, enemies never enter WALL, WELL, or LOOPHOLE cells.
     *
     * @param cellType the type of the candidate target cell (may be null if out of bounds).
     * @return {@code true} if the cell is FLOOR, ENTRANCE, or EXIT; {@code false} otherwise.
     */
    public static boolean canEnter(CellType cellType) {
        // Reject null (out-of-bounds) and forbidden terrain types (WALL, WELL, LOOPHOLE).
        return cellType == CellType.FLOOR
                || cellType == CellType.ENTRANCE
                || cellType == CellType.EXIT;
    }
}
