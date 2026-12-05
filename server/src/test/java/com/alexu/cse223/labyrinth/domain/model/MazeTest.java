package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MazeTest {

    // Checks dimensions and row/column lookup using Position's (x, y) coordinates.
    @Test
    void storesDimensionsAndLooksUpCellsByPosition() {
        Maze maze = createMaze();

        assertEquals(8, maze.getWidth());
        assertEquals(8, maze.getHeight());
        assertEquals(CellType.WELL, maze.cellAt(new Position(3, 1)));
        assertEquals(CellType.WALL, maze.cellAt(new Position(1, 3)));
    }

    // Checks that out-of-bounds cell lookups return null.
    @Test
    void cellAtReturnsNullOutsideMaze() {
        assertNull(createMaze().cellAt(new Position(8, 1)));
    }

    // Checks that entrance and exits are returned as (column, row) positions.
    @Test
    void findsEntranceAndExits() {
        Maze maze = createMaze();

        assertEquals(new Position(1, 1), maze.entrance());
        assertEquals(
                Arrays.asList(new Position(5, 1), new Position(6, 6)),
                maze.exits()
        );
    }

    // Checks that missing entrance and exit markers are reported.
    @Test
    void rejectsMissingEntranceAndExitsWhenQueried() {
        CellType[][] cells = wallGrid();
        Maze maze = new Maze(8, 8, cells, Map.of());

        assertThrows(IllegalStateException.class, maze::entrance);
        assertThrows(IllegalStateException.class, maze::exits);
    }

    // Checks that loophole partners are available from either endpoint.
    @Test
    void findsLoopholePartnerInBothDirections() {
        Maze maze = createMaze();
        Position first = new Position(2, 1);
        Position second = new Position(4, 5);

        assertEquals(second, maze.loopholePartner(first));
        assertEquals(first, maze.loopholePartner(second));
    }

    // Checks that non-loophole and out-of-bounds positions have no partner.
    @Test
    void returnsNullWhenPositionHasNoLoopholePartner() {
        Maze maze = createMaze();

        assertNull(maze.loopholePartner(new Position(3, 1)));
        assertNull(maze.loopholePartner(new Position(8, 1)));
    }

    // Checks walkability for each cell type and an out-of-bounds position.
    @Test
    void checksWalkableCells() {
        Maze maze = createMaze();

        assertTrue(maze.isWalkable(new Position(1, 1)));
        assertTrue(maze.isWalkable(new Position(4, 1)));
        assertTrue(maze.isWalkable(new Position(3, 1)));
        assertTrue(maze.isWalkable(new Position(5, 1)));
        assertTrue(maze.isWalkable(new Position(2, 1)));
        assertFalse(maze.isWalkable(new Position(0, 0)));
        assertFalse(maze.isWalkable(new Position(8, 1)));
    }

    // Checks that null positions are rejected by bounds checking.
    @Test
    void rejectsNullPositionForBoundsCheck() {
        assertThrows(IllegalArgumentException.class,
                () -> createMaze().isWithinBounds(null));
    }

    // Checks that maze construction rejects dimensions outside the supported range.
    @Test
    void rejectsDimensionsOutsideSupportedRange() {
        CellType[][] cells = wallGrid();

        assertThrows(IllegalArgumentException.class,
                () -> new Maze(7, 8, cells, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Maze(41, 8, cells, Map.of()));
    }

    // Checks that maze construction rejects null cell data or loophole mappings.
    @Test
    void rejectsNullMazeData() {
        CellType[][] cells = wallGrid();

        assertThrows(IllegalArgumentException.class,
                () -> new Maze(8, 8, null, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Maze(8, 8, cells, null));
    }

    // Checks that row count, row width, and null rows must match the dimensions.
    @Test
    void rejectsMalformedCellGrids() {
        CellType[][] wrongRowCount = new CellType[7][8];
        CellType[][] wrongColumnCount = new CellType[8][7];
        CellType[][] nullRow = wallGrid();
        nullRow[3] = null;

        assertThrows(IllegalArgumentException.class,
                () -> new Maze(8, 8, wrongRowCount, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Maze(8, 8, wrongColumnCount, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Maze(8, 8, nullRow, Map.of()));
    }

    // Checks that the maze keeps its own copies of the grid and loophole map.
    @Test
    void copiesCellsAndLoopholePairs() {
        CellType[][] cells = wallGrid();
        Position first = new Position(2, 1);
        Position second = new Position(4, 5);
        cells[first.y()][first.x()] = CellType.LOOPHOLE;
        cells[second.y()][second.x()] = CellType.LOOPHOLE;
        Map<Position, Position> pairs = new HashMap<>(Map.of(first, second, second, first));
        Maze maze = new Maze(8, 8, cells, pairs);

        cells[first.y()][first.x()] = CellType.WALL;
        pairs.clear();

        assertEquals(CellType.LOOPHOLE, maze.cellAt(first));
        assertEquals(second, maze.loopholePartner(first));
    }

    private static Maze createMaze() {
        CellType[][] cells = wallGrid();
        cells[1][1] = CellType.ENTRANCE;
        cells[1][2] = CellType.FLOOR;
        cells[1][3] = CellType.WELL;
        cells[1][4] = CellType.FLOOR;
        cells[1][5] = CellType.EXIT;
        cells[1][2] = CellType.LOOPHOLE;
        cells[5][4] = CellType.LOOPHOLE;
        cells[6][6] = CellType.EXIT;

        Position first = new Position(2, 1);
        Position second = new Position(4, 5);
        Map<Position, Position> pairs = Map.of(first, second, second, first);
        return new Maze(8, 8, cells, pairs);
    }

    private static CellType[][] wallGrid() {
        CellType[][] cells = new CellType[8][8];
        for (CellType[] row : cells) {
            Arrays.fill(row, CellType.WALL);
        }
        return cells;
    }
}
