package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionTest {

    // Checks that moving up decreases the row coordinate.
    @Test
    void movesUp() {
        assertEquals(new Position(3, 1), new Position(3, 2).move(Direction.UP));
    }

    // Checks that moving down increases the row coordinate.
    @Test
    void movesDown() {
        assertEquals(new Position(3, 3), new Position(3, 2).move(Direction.DOWN));
    }

    // Checks that moving left decreases the column coordinate.
    @Test
    void movesLeft() {
        assertEquals(new Position(2, 2), new Position(3, 2).move(Direction.LEFT));
    }

    // Checks that moving right increases the column coordinate.
    @Test
    void movesRight() {
        assertEquals(new Position(4, 2), new Position(3, 2).move(Direction.RIGHT));
    }
}
