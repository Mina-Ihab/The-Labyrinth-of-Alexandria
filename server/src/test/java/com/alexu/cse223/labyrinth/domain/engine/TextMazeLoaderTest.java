package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.TextMazeLoader;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

class TextMazeLoaderTest {

    @TempDir
    Path tempDir; // JUnit creates a temporary directory and cleans it up after the test.

    private final TextMazeLoader loader = new TextMazeLoader();

    // ---------- valid mazes ----------

    // Verifies a valid maze loads with the expected dimensions, entrance, and exit.
    @Test
    void loadReturnsValidMaze() throws IOException {
        Path file = writeMaze("""
                ########
                #S....E#
                #......#
                #......#
                #......#
                #......#
                #......#
                ########
                """);

        Maze maze = loader.load(file.toString());

        assertEquals(8, maze.getWidth());
        assertEquals(8, maze.getHeight());
        assertEquals(new Position(1, 1), maze.entrance());
        assertEquals(List.of(new Position(6, 1)), maze.exits());
    }

    // Verifies loophole cells are parsed and each endpoint points to the other.
    @Test
    void loadReadsCellsAndPairsLoopholes() throws IOException {
        Path file = writeMaze("""
                ########
                #S1...E#
                #......#
                #......#
                #......#
                #......#
                #...1..#
                ########
                """);

        Maze maze = loader.load(file.toString());
        // Position is (column, row), unlike the grid's [row][column] indexing.
        Position first = new Position(2, 1);
        Position second = new Position(4, 6);

        assertEquals(CellType.LOOPHOLE, maze.cellAt(first));
        assertEquals(CellType.LOOPHOLE, maze.cellAt(second));
        assertEquals(second, maze.loopholePartner(first));
        assertEquals(first, maze.loopholePartner(second));
    }

    // Verifies validation accepts an exit reachable through a loophole pair.
    @Test
    void loadAllowsExitReachableThroughLoopholes() throws IOException {
        Path file = writeMaze("""
                ########
                #S1#####
                ########
                ########
                ########
                #####1E#
                ########
                ########
                """);

        assertDoesNotThrow(() -> loader.load(file.toString()));
    }

    // ---------- parse errors (reported by load) ----------

    // Verifies loading rejects rows with different lengths.
    @Test
    void loadRejectsRowsWithDifferentLengths() throws IOException {
        Path file = writeMaze("""
                ########
                #S....E#
                #########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies loading rejects characters that are not valid maze symbols.
    @Test
    void loadRejectsUnknownCellSymbol() throws IOException {
        Path file = writeMaze("""
                ########
                #S...XE#
                #......#
                #......#
                #......#
                #......#
                #......#
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies loading rejects a loophole digit without a matching partner.
    @Test
    void loadRejectsLoopholeWithoutPartner() throws IOException {
        Path file = writeMaze("""
                ########
                #S1...E#
                #......#
                #......#
                #......#
                #......#
                #......#
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies loading rejects an empty file as invalid input.
    @Test
    void loadRejectsEmptyFile() throws IOException {
        Path file = writeMaze("");

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies a missing maze file produces a loading error.
    @Test
    void loadThrowsWhenFileDoesNotExist() {
        assertThrows(RuntimeException.class,
                () -> loader.load(tempDir.resolve("missing.txt").toString()));
    }

    // ---------- validation errors ----------

    // Verifies validation rejects mazes smaller than the minimum dimensions.
    @Test
    void loadRejectsMazeBelowMinimumSize() throws IOException {
        Path file = writeMaze("""
                ########
                #S....E#
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies validation requires exactly one entrance.
    @Test
    void loadRejectsTwoEntrances() throws IOException {
        Path file = writeMaze("""
                ########
                #S....E#
                #S.....#
                #......#
                #......#
                #......#
                #......#
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies validation requires at least one exit.
    @Test
    void loadRejectsMazeWithoutExit() throws IOException {
        Path file = writeMaze("""
                ########
                #S.....#
                #......#
                #......#
                #......#
                #......#
                #......#
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // Verifies validation rejects an exit that cannot be reached from the entrance.
    @Test
    void loadRejectsUnreachableExit() throws IOException {
        Path file = writeMaze("""
                ########
                #S######
                ########
                ########
                ########
                ######E#
                ########
                ########
                """);

        assertThrows(IllegalArgumentException.class, () -> loader.load(file.toString()));
    }

    // ---------- Mockito ----------

    // Verifies an I/O failure is wrapped with a useful message and retains its cause.
    @Test
    void loadWrapsIoExceptionFromFileSystem() {
        // Mockito replaces the static Files.readAllLines only inside this block.
        try (MockedStatic<Files> files = mockStatic(Files.class)) {
            files.when(() -> Files.readAllLines(any(Path.class)))
                 .thenThrow(new IOException("disk error"));

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> loader.load("any.txt"));

            assertTrue(ex.getMessage().contains("Failed to load maze"));
            assertInstanceOf(IOException.class, ex.getCause());
        }
    }

    // ---------- helper ----------

    private Path writeMaze(String content) throws IOException {
        return Files.writeString(tempDir.resolve("maze.txt"), content);
    }
}