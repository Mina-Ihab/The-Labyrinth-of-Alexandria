package com.alexu.cse223.labyrinth.domain.engine;

/**
 * Source of randomness for the game. Injected so tests can control it.
 */
public interface RandomSource {
    /**
     * @param bound the exclusive upper limit, must be positive.
     * @return a number from 0 (inclusive) to bound (exclusive).
     */
    int nextInt(int bound);

    /** @return a number from 0.0 (inclusive) to 1.0 (exclusive). */
    double nextDouble();
}