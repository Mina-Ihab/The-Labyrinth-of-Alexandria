package com.alexu.cse223.labyrinth.domain.engine;

import java.util.Random;

/**
 * {@link RandomSource} backed by a {@link Random} instance.
 */
public class SeededRandomSource implements RandomSource {
    private final Random random;

    /**
     * Creates a new seeded random source from the given seed.
     *
     * @param seed the seed for deterministic sequence generation.
     */
    public SeededRandomSource(long seed) {
        this(new Random(seed));
    }

    /**
     * Wraps an existing {@link Random} instance so multiple components can share one stream.
     *
     * @param random the {@link Random} instance to wrap.
     * @throws IllegalArgumentException if {@code random} is {@code null}.
     */
    public SeededRandomSource(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random instance must not be null.");
        }
        this.random = random;
    }

    @Override
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    @Override
    public double nextDouble() {
        return random.nextDouble();
    }
}
