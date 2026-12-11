package com.alexu.cse223.labyrinth.domain.model;

/**
 * Represents the main character attributes, such as the player position
 * and the player's lives.
 */
public class Hero {
    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;

    private Position position;
    private int lives;

    /**
     * Construct a hero with his starter attribute.
     * @param startPos the starting position of the player (entrance position).
     * @throws IllegalArgumentException when the position is null value.
     */
    public Hero(Position startPos) {
        if (startPos == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.position = startPos;
        this.lives = START_LIVES;
    }

    /**
     * Make the player lose a live, if his lives are not zero.
     */
    public void loseLife() {

        if (this.lives == 0) {
            return;
        }

        this.lives--;
    }

    /**
     * Make the player gain a live, if his lives does not exceed the maximum lives (5).
     */
    public void gainLife() {

        if (this.lives >= MAX_LIVES) {
            return;
        }

        this.lives++;
    }

    /**
     * @return the player position
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Update the player's position to the new position.
     * @param position the new position of the player.
     * @throws IllegalArgumentException when the position is null value.
     */
    public void setPosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.position = position;
    }

    /**
     * @return the number of lives of the player.
     */
    public int getLives() {
        return lives;
    }

}
