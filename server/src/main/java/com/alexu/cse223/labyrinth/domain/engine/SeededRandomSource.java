package com.alexu.cse223.labyrinth.domain.engine;

public class SeededRandomSource implements RandomSource {
    private final java.util.Random random;

    public SeededRandomSource(long seed) {
        this.random = new java.util.Random(seed);
    }

    @Override public int nextInt(int bound) { return random.nextInt(bound); }
    @Override public double nextDouble()    { return random.nextDouble(); }
}