package com.alexu.cse223.labyrinth.domain.model.input;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads a maze from a plain text file, where each character represents one cell.
 * Matching digits from '1' to '9' represent paired loopholes.
 */

record ParsedMaze(CellType[][] grid, Map<Position, Position> pairs) {}

public class TextMazeParser {

    /**
     * Read a text file and convert each character into a cell type.
     * The width is the length of the first line, and every other line must match it.
     * @param filename the path to the text maze file.
     * @return the parsed cell grid and loophole pairs.
     * @throws IllegalArgumentException if a row is uneven, a symbol is unknown,
     * or a loophole digit does not appear exactly twice.
     * @throws RuntimeException if the file cannot be read.
     */
    public ParsedMaze parse(String filename) {
        CellType[][] maze;
        Map<Character, Position> seen = new HashMap<>();      // digit -> first cell
        Map<Position, Position> pairs = new HashMap<>();      // cell -> partner cell
        Set<Character> completedDigits = new HashSet<>();    // digits already paired

        try {
            List<String> lines = Files.readAllLines(Paths.get(filename));
            if (lines.isEmpty()) {
                throw new IllegalArgumentException("Maze file is empty: " + filename);
            }

            int row = lines.size();
            int col = lines.get(0).length();
            maze = new CellType[row][col];

            for (int i = 0; i < row; i++) {
                if (lines.get(i).length() != col) {
                    throw new IllegalArgumentException("Row " + i + " has wrong length");
                }

                for (int j = 0; j < col; j++) {
                    char c = lines.get(i).charAt(j);

                    if (c >= '1' && c <= '9') {              // loophole digit
                        maze[i][j] = CellType.LOOPHOLE;
                        Position here = new Position(j, i);
                        // i = array row (y); j = array column (x).

                        if (seen.containsKey(c)) {
                            completedDigits.add(c);
                            Position other = seen.remove(c); // the twin
                            pairs.put(here, other);
                            pairs.put(other, here);
                        } 
                        else if (completedDigits.contains(c)) {
                            throw new IllegalArgumentException(
                                    "Loophole digit appears more than twice: " + c);
                        } 
                        else {
                            seen.put(c, here);
                        }
                    } 
                    else {
                        maze[i][j] = toCell(c);
                    }
                }
            }
        } 
        catch (IOException e) {
            throw new RuntimeException("Failed to load maze from " + filename, e);
        }

        if (!seen.isEmpty()) {                               // leftover = no partner
            throw new IllegalArgumentException("Loophole without a partner: " + seen.keySet());
        }

        return new ParsedMaze(maze, pairs);
    }

    /**
     * Translate one non-digit text symbol into its cell type.
     * @param s the character read from the file.
     * @return the cell type that the symbol represents.
     * @throws IllegalArgumentException if the symbol is unknown.
     */
    private CellType toCell(char s) {
        return switch (s) {
            case '#' -> CellType.WALL;
            case '.' -> CellType.FLOOR;
            case 'S' -> CellType.ENTRANCE;
            case 'E' -> CellType.EXIT;
            case 'W' -> CellType.WELL;
            default -> throw new IllegalArgumentException("Unknown maze cell: " + s);
        };
    }
}