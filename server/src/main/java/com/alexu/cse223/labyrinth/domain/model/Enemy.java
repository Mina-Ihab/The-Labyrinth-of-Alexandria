package com.alexu.cse223.labyrinth.domain.model;

/**
 * Represents the enemy class, that holds the enemy's position.
 */
public class Enemy {
    private Position position;

    /**
     * Construct the enemy, with its starter position.
     * @param enemyPos the starter position of the enemy.
     * @throws IllegalArgumentException when the position is null value.
     */
    public Enemy(Position enemyPos) {
        if (enemyPos == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.position = enemyPos;
    }

    /**
     * @return the enemy's position.
     */
    public Position getPosition() {
        return this.position;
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
}
