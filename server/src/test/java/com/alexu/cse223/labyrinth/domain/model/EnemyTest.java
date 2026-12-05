package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnemyTest {

    // Checks that an enemy stores its initial position and accepts a valid update.
    @Test
    void storesAndUpdatesPosition() {
        Position start = new Position(2, 3);
        Position next = new Position(4, 5);
        Enemy enemy = new Enemy(start);

        assertEquals(start, enemy.getPosition());
        enemy.setPosition(next);
        assertEquals(next, enemy.getPosition());
    }

    // Checks that an enemy cannot be created or moved to a null position.
    @Test
    void rejectsNullPositions() {
        assertThrows(IllegalArgumentException.class, () -> new Enemy(null));

        Enemy enemy = new Enemy(new Position(1, 1));
        assertThrows(IllegalArgumentException.class, () -> enemy.setPosition(null));
    }

    // Checks that enemies can enter only floor, entrance, and exit cells.
    @Test
    void canEnterOnlyAllowedCellTypes() {
        assertTrue(Enemy.canEnter(CellType.FLOOR));
        assertTrue(Enemy.canEnter(CellType.ENTRANCE));
        assertTrue(Enemy.canEnter(CellType.EXIT));
        assertFalse(Enemy.canEnter(CellType.WALL));
        assertFalse(Enemy.canEnter(CellType.WELL));
        assertFalse(Enemy.canEnter(CellType.LOOPHOLE));
        assertFalse(Enemy.canEnter(null));
    }
}
