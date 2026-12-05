package com.alexu.cse223.labyrinth.domain.model.input;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TextMazeParserTest {

    @TempDir
    Path tempDir;

    private final TextMazeParser parser = new TextMazeParser();

    @Test
    void parseReadsCellSymbolsAndPairsLoopholes() throws IOException {
        ParsedMaze parsed = parser.parse(writeMaze("""
                ########
                #S1W..E#
                #......#
                #......#
                #......#
                #......#
                #...1..#
                ########
                """).toString());
        Position first = new Position(2, 1);
        Position second = new Position(4, 6);

        assertEquals(CellType.ENTRANCE, parsed.grid()[1][1]);
        assertEquals(CellType.LOOPHOLE, parsed.grid()[1][2]);
        assertEquals(CellType.WELL, parsed.grid()[1][3]);
        assertEquals(CellType.EXIT, parsed.grid()[1][6]);
        assertEquals(Map.of(first, second, second, first), parsed.pairs());
    }

    @Test
    void parseRejectsRowsWithDifferentLengths() throws IOException {
        Path file = writeMaze("""
                ########
                #S....E#
                #########
                """);

        assertThrows(IllegalArgumentException.class, () -> parser.parse(file.toString()));
    }

    @Test
    void parseRejectsUnknownCellSymbols() throws IOException {
        Path file = writeMaze("""
                ########
                #S...XE#
                """);

        assertThrows(IllegalArgumentException.class, () -> parser.parse(file.toString()));
    }

    @Test
    void parseRejectsLoopholesWithoutPartners() throws IOException {
        Path file = writeMaze("""
                ########
                #S1...E#
                """);

        assertThrows(IllegalArgumentException.class, () -> parser.parse(file.toString()));
    }

    @Test
    void parseRejectsLoopholeDigitsUsedMoreThanTwice() throws IOException {
        Path file = writeMaze("""
                ########
                #S11..E#
                #11....#
                """);

        assertThrows(IllegalArgumentException.class, () -> parser.parse(file.toString()));
    }

    @Test
    void parseRejectsEmptyFiles() throws IOException {
        Path file = writeMaze("");

        assertThrows(IllegalArgumentException.class, () -> parser.parse(file.toString()));
    }

    @Test
    void parseWrapsFileReadFailures() {
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> parser.parse(tempDir.resolve("missing.txt").toString()));

        assertInstanceOf(IOException.class, exception.getCause());
    }

    private Path writeMaze(String content) throws IOException {
        return Files.writeString(tempDir.resolve("maze.txt"), content);
    }
}
