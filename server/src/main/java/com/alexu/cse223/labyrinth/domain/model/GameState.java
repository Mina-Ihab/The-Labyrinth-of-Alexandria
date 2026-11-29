package com.alexu.cse223.labyrinth.domain.model;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;

import java.time.Instant;

/**
 * Represents the game state, which holds the current turn,
 * the number of gems collected, the game status, the starting time,
 * and the seed used for random generation.
 */
public class GameState {
    private int turn;
    private int gemsCollected;
    private GameStatus status;
    private final Instant startedAt;
    private final long seed;

    /**
     * Construct a game state with its starting turn, collected gems,
     * current status, starting time, and random seed.
     * @param startingTurn the starting turn of the game.
     * @param gemsCollected the number of gems collected by the player.
     * @param status the current status of the game.
     * @param startedAt the starting time of the game.
     * @param seed the seed used for random generation.
     * @throws IllegalArgumentException if the starting turn or gems collected is negative,
     * or if the status or starting time is null.
     */
    public GameState(int startingTurn, int gemsCollected, GameStatus status, Instant startedAt, long seed) {
        if (startingTurn < 0) {
            throw new IllegalArgumentException("Starting turn must be greater than or equal to 0.");
        }

        if (gemsCollected < 0) {
            throw new IllegalArgumentException("Gems collected must be greater than or equal to 0.");
        }

        if (status == null) {
            throw new IllegalArgumentException("Game status must be non null.");
        }

        if (startedAt == null) {
            throw new IllegalArgumentException("Start time must be non null.");
        }

        this.turn = startingTurn;
        this.gemsCollected = gemsCollected;
        this.status = status;
        this.startedAt = startedAt;
        this.seed = seed;
    }

    /**
     * @return the current turn of the game.
     */
    public int getTurn() {
        return this.turn;
    }

    /**
     * @param turn the new turn of the game.
     */
    public void setTurn(int turn) {
        this.turn = turn;
    }

    /**
     * @return the number of gems collected by the player.
     */
    public int getGemsCollected() {
        return this.gemsCollected;
    }

    /**
     * @param gemsCollected the new number of collected gems.
     */
    public void setGemsCollected(int gemsCollected) {
        this.gemsCollected = gemsCollected;
    }

    /**
     * @return the current status of the game.
     */
    public GameStatus getStatus() {
        return this.status;
    }

    /**
     * @param status the new status of the game.
     */
    public void setStatus(GameStatus status) {
        this.status = status;
    }

    /**
     * @return the starting time of the game.
     */
    public Instant getStartedAt() {
        return this.startedAt;
    }

    /**
     * @return the seed used for the maze.
     */
    public long getSeed() {
        return this.seed;
    }
}
