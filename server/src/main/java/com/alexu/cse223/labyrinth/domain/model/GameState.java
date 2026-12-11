package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;

import java.time.Duration;
import java.time.Instant;

/**
 * Represents the game state, which holds the current turn,
 * the number of gems collected, the game status, the starting time,
 * the ending time when finished, and the seed used for random generation.
 */
public class GameState {
    private int turn;
    private int gemsCollected;
    private GameStatus status;
    private final Instant startedAt;
    private Instant endedAt;
    private final long seed;

    /**
     * Construct a game state with its starting turn, collected gems,
     * current status, starting time, and random seed.
     *
     * @param startingTurn  the starting turn of the game.
     * @param gemsCollected the number of gems collected by the player.
     * @param status        the current status of the game.
     * @param startedAt     the starting time of the game.
     * @param seed          the seed used for random generation.
     * @throws IllegalArgumentException if the starting turn or gems collected is negative,
     *                                  or if the status or starting time is null.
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
        this.endedAt = (status == GameStatus.WON || status == GameStatus.LOST) ? startedAt : null;
        this.seed = seed;
    }

    /**
     * @return the current turn of the game.
     */
    public int getTurn() {
        return this.turn;
    }

    /**
     * @param turn the new turn of the game (must be non-negative).
     * @throws IllegalArgumentException if {@code turn} is negative.
     */
    public void setTurn(int turn) {
        if (turn < 0) {
            throw new IllegalArgumentException("Turn cannot be negative.");
        }
        this.turn = turn;
    }

    /**
     * @return the number of gems collected by the player.
     */
    public int getGemsCollected() {
        return this.gemsCollected;
    }

    /**
     * @param gemsCollected the new number of collected gems (must be non-negative).
     * @throws IllegalArgumentException if {@code gemsCollected} is negative.
     */
    public void setGemsCollected(int gemsCollected) {
        if (gemsCollected < 0) {
            throw new IllegalArgumentException("Gems collected cannot be negative.");
        }
        this.gemsCollected = gemsCollected;
    }

    /**
     * @return the current status of the game.
     */
    public GameStatus getStatus() {
        return this.status;
    }

    /**
     * Updates the game status and records or clears the ending timestamp
     * when transitioning to or from a finished state.
     *
     * @param status the new status of the game.
     */
    public void setStatus(GameStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Game status cannot be null.");
        }
        this.status = status;
        if (status == GameStatus.WON || status == GameStatus.LOST) {
            if (this.endedAt == null) {
                this.endedAt = Instant.now();
            }
        } else if (status == GameStatus.PLAYING) {
            this.endedAt = null;
        }
    }

    /**
     * @return the starting time of the game.
     */
    public Instant getStartedAt() {
        return this.startedAt;
    }

    /**
     * @return the ending time of the game, or {@code null} if still in progress.
     */
    public Instant getEndedAt() {
        return this.endedAt;
    }

    /**
     * @return the seed used for the maze.
     */
    public long getSeed() {
        return this.seed;
    }

    /**
     * Calculates the elapsed play time in whole seconds up to {@code endedAt}
     * if finished, or up to {@link Instant#now()} while still playing.
     *
     * @return non-negative elapsed time in seconds.
     */
    public long getElapsedSeconds() {
        Instant effectiveEnd = (this.endedAt != null) ? this.endedAt : Instant.now();
        long seconds = Duration.between(this.startedAt, effectiveEnd).getSeconds();
        return Math.max(0L, seconds);
    }

    /**
     * Computes the player's score from collected gems, remaining lives,
     * turns taken, elapsed time, and win bonus, clamped at zero.
     *
     * @param remainingLives the hero's remaining lives.
     * @return non-negative calculated score.
     */
    public int calculateScore(int remainingLives) {
        int safeLives = Math.max(0, remainingLives);
        int winBonus = (this.status == GameStatus.WON) ? 500 : 0;
        int gemPoints = this.gemsCollected * 150;
        int lifePoints = safeLives * 100;
        int turnPenalty = this.turn * 5;
        int timePenalty = (int) Math.min(300L, getElapsedSeconds() * 2);
        int rawScore = winBonus + gemPoints + lifePoints - turnPenalty - timePenalty;
        return Math.max(0, rawScore);
    }
}