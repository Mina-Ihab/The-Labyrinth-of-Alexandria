package com.alexu.cse223.labyrinth.domain.model.input;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MazeValidatorTest {

    private final MazeValidator validator = new MazeValidator();

    @Test
    void validateAcceptsReachableExit() {
        CellType[][] grid = wallGrid(8, 8);
        grid[1][1] = CellType.ENTRANCE;
        grid[1][2] = CellType.FLOOR;
        grid[1][3] = CellType.EXIT;

        assertDoesNotThrow(() -> validator.validate(grid, Map.of()));
    }

    @Test
    void validateRejectsMazeBelowMinimumSize() {
        CellType[][] grid = wallGrid(7, 8);
        grid[1][1] = CellType.ENTRANCE;
        grid[1][2] = CellType.EXIT;

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(grid, Map.of()));
    }

    @Test
    void validateRejectsMissingOrMultipleEntrances() {
        CellType[][] missingEntrance = wallGrid(8, 8);
        missingEntrance[1][2] = CellType.EXIT;

        CellType[][] multipleEntrances = wallGrid(8, 8);
        multipleEntrances[1][1] = CellType.ENTRANCE;
        multipleEntrances[1][2] = CellType.ENTRANCE;
        multipleEntrances[1][3] = CellType.EXIT;

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(missingEntrance, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(multipleEntrances, Map.of()));
    }

    @Test
    void validateRejectsMazeWithoutExit() {
        CellType[][] grid = wallGrid(8, 8);
        grid[1][1] = CellType.ENTRANCE;

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(grid, Map.of()));
    }

    @Test
    void validateRejectsUnreachableExit() {
        CellType[][] grid = wallGrid(8, 8);
        grid[1][1] = CellType.ENTRANCE;
        grid[6][6] = CellType.EXIT;

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(grid, Map.of()));
    }

    @Test
    void validateFindsExitReachedThroughLoopholes() {
        CellType[][] grid = wallGrid(8, 8);
        Position first = new Position(2, 1);
        Position second = new Position(5, 5);
        grid[1][1] = CellType.ENTRANCE;
        grid[first.y()][first.x()] = CellType.LOOPHOLE;
        grid[second.y()][second.x()] = CellType.LOOPHOLE;
        grid[5][6] = CellType.EXIT;
        Map<Position, Position> pairs = Map.of(first, second, second, first);

        assertDoesNotThrow(() -> validator.validate(grid, pairs));
    }

    @Test
    void validateDoesNotContinueFromTheEntryLoophole() {
        CellType[][] grid = wallGrid(8, 8);
        Position first = new Position(2, 1);
        Position second = new Position(5, 5);
        grid[1][1] = CellType.ENTRANCE;
        grid[first.y()][first.x()] = CellType.LOOPHOLE;
        grid[3][1] = CellType.EXIT;
        grid[second.y()][second.x()] = CellType.LOOPHOLE;
        Map<Position, Position> pairs = Map.of(first, second, second, first);

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(grid, pairs));
    }

    @Test
    void validateRejectsLoopholeWithoutPartner() {
        CellType[][] grid = wallGrid(8, 8);
        grid[1][1] = CellType.ENTRANCE;
        grid[1][2] = CellType.LOOPHOLE;
        grid[1][3] = CellType.EXIT;

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(grid, Map.of()));
    }

    private static CellType[][] wallGrid(int height, int width) {
        CellType[][] grid = new CellType[height][width];
        for (CellType[] row : grid) {
            Arrays.fill(row, CellType.WALL);
        }
        return grid;
    }
}
