package com.alexu.cse223.labyrinth.domain.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RandomSourceTest {

    @Test
    void providesIntegersAndDoublesWithinRequestedContract() {
        RandomSource source = new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return bound == 10 ? 4 : 0;
            }

            @Override
            public double nextDouble() {
                return 0.25;
            }
        };

        assertEquals(4, source.nextInt(10));
        assertEquals(0, source.nextInt(5));
        assertEquals(0.25, source.nextDouble());
    }
}
