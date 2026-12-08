package com.alexu.cse223.labyrinth.domain.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeededRandomSourceTest {

    @Test
    void nextIntReturnsValuesWithinExclusiveBound() {
        RandomSource source = new SeededRandomSource(42L);

        for (int i = 0; i < 100; i++) {
            int value = source.nextInt(10);
            assertTrue(value >= 0);
            assertTrue(value < 10);
        }
    }

    @Test
    void nextDoubleReturnsValuesWithinUnitInterval() {
        RandomSource source = new SeededRandomSource(42L);

        for (int i = 0; i < 100; i++) {
            double value = source.nextDouble();
            assertTrue(value >= 0.0);
            assertTrue(value < 1.0);
        }
    }

    @Test
    void sameSeedProducesTheSameSequence() {
        RandomSource first = new SeededRandomSource(12345L);
        RandomSource second = new SeededRandomSource(12345L);

        for (int i = 0; i < 20; i++) {
            assertEquals(first.nextInt(100), second.nextInt(100));
            assertEquals(first.nextDouble(), second.nextDouble());
        }
    }

    @Test
    void differentSeedsProduceDifferentSequences() {
        RandomSource first = new SeededRandomSource(1L);
        RandomSource second = new SeededRandomSource(2L);

        boolean differs = false;
        for (int i = 0; i < 20; i++) {
            if (first.nextInt(1_000) != second.nextInt(1_000)) {
                differs = true;
                break;
            }
        }

        assertTrue(differs);
    }

    @Test
    void nextIntRejectsNonPositiveBounds() {
        RandomSource source = new SeededRandomSource(42L);

        assertThrows(IllegalArgumentException.class, () -> source.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> source.nextInt(-1));
    }
}
