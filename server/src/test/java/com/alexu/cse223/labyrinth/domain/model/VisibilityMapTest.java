package com.alexu.cse223.labyrinth.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VisibilityMapTest {

    @Test
    void revealsHeroCardinalCellsAndOnlyAdjacentDiagonals() {
        VisibilityMap visibility = new VisibilityMap(8, 8, true);
        visibility.update(new Position(3, 3), 0);

        boolean[][] discovered = visibility.discoveredCells(0);

        assertTrue(discovered[3][3]);
        assertTrue(discovered[1][3]);
        assertTrue(discovered[5][3]);
        assertTrue(discovered[3][1]);
        assertTrue(discovered[3][5]);
        assertTrue(discovered[2][2]);
        assertTrue(discovered[4][4]);
        assertFalse(discovered[5][5]);
        assertFalse(discovered[3][6]);
    }

    @Test
    void remembersCellsForThreeTurnsAfterTheyLeaveTheHeroView() {
        VisibilityMap visibility = new VisibilityMap(8, 8, true);
        visibility.update(new Position(3, 3), 0);
        visibility.update(new Position(4, 3), 1);

        assertTrue(visibility.discoveredCells(3)[5][3]);
        assertFalse(visibility.discoveredCells(4)[5][3]);
    }

    @Test
    void refreshesMemoryWhileCellRemainsInView() {
        VisibilityMap visibility = new VisibilityMap(8, 8, true);
        visibility.update(new Position(3, 3), 0);
        visibility.update(new Position(4, 3), 1);
        visibility.update(new Position(5, 3), 2);

        assertTrue(visibility.discoveredCells(5)[4][4]);
        assertFalse(visibility.discoveredCells(6)[4][4]);
    }

    @Test
    void normalModeKeepsEveryCellVisible() {
        VisibilityMap visibility = new VisibilityMap(3, 2, false);

        boolean[][] discovered = visibility.discoveredCells(0);

        assertEquals(2, discovered.length);
        assertEquals(3, discovered[0].length);
        assertTrue(discovered[0][0]);
        assertTrue(discovered[1][2]);
    }
}
