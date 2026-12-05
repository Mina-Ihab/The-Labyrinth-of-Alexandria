package com.alexu.cse223.labyrinth.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GemTest {

    // Checks that a gem retains its spawning position.
    @Test
    void storesPosition() {
        Position position = new Position(3, 4);

        assertEquals(position, new Gem(position).getPosition());
    }

    // Checks that a gem cannot be created without a position.
    @Test
    void rejectsNullPosition() {
        assertThrows(IllegalArgumentException.class, () -> new Gem(null));
    }
}
