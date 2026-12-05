package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.interfaces.MazeSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * Loads a maze from a plain text file, where each character is one cell.
 * Symbols: '#' wall, '.' floor, 'S' entrance, 'E' exit, 'W' well,
 * and the digits '1' to '9' for loopholes. Two cells with the same digit
 * are partners. The loader reads the file, checks that the maze is playable,
 * and then builds the {@link Maze}.
 */
public class TextMazeLoader implements MazeSource {

    private static final int MIN_MAZE_SIZE = 8;
    private static final int MAX_MAZE_SIZE = 40;

    /** The grid of cells and the loophole pairs read from a file. */
    private record ParsedMaze(CellType[][] grid, Map<Position, Position> pairs) {}

    /**
     * Load a maze from a text file: parse it, validate it, then build the maze.
     * @param filename the path of the text file to load.
     * @return a valid maze, never null.
     * @throws IllegalArgumentException if the file content is not a valid maze.
     * @throws RuntimeException if the file cannot be read.
     */
    @Override
    public Maze load(String filename) {
        ParsedMaze parsed = parse(filename);
        validate(parsed.grid(), parsed.pairs());
        return new Maze(parsed.grid()[0].length, parsed.grid().length,
                        parsed.grid(), parsed.pairs());
    }

    /**
     * Read a text file and convert each character into a cell type.
     * The width of the maze is the length of the first line, and every other
     * line must have the same length. Each digit must appear exactly twice.
     * @param filename the path of the text file to read.
     * @return the grid of cell types and the loophole pairs.
     * @throws IllegalArgumentException if the file is empty, a line has a different
     * length from the first line, a character is unknown, or a digit has no partner.
     * @throws RuntimeException if the file cannot be read.
     */
    private ParsedMaze parse(String filename) {
        CellType[][] maze;
        Map<Character, Position> seen = new HashMap<>();    // digit -> first cell
        Map<Position, Position> pairs = new HashMap<>();    // cell  -> partner cell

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
                        Position here = new Position(j, i);  // x = column, y = row

                        if (seen.containsKey(c)) {
                            Position other = seen.remove(c); // the twin
                            pairs.put(here, other);
                            pairs.put(other, here);
                        } else {
                            seen.put(c, here);
                        }
                    } else {
                        maze[i][j] = toCell(c);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load maze from " + filename, e);
        }

        if (!seen.isEmpty()) {
            throw new IllegalArgumentException("Loophole without a partner: " + seen.keySet());
        }
        return new ParsedMaze(maze, pairs);
    }

    /**
     * Translate one non-digit text symbol into its cell type.
     * @param s the character read from the file.
     * @return the cell type that the symbol represents.
     * @throws IllegalArgumentException if the symbol is not one of
     * '#', '.', 'S', 'E' or 'W'.
     */
    private CellType toCell(char s) {
        switch (s) {
            case '#': return CellType.WALL;
            case '.': return CellType.FLOOR;
            case 'S': return CellType.ENTRANCE;
            case 'E': return CellType.EXIT;
            case 'W': return CellType.WELL;
            default:
                throw new IllegalArgumentException("Unknown maze cell: " + s);
        }
    }

    /**
     * Check that the grid forms a playable maze, and throw an exception if not.
     * It checks the size (8 to 40 in both directions), exactly one entrance and
     * at least one exit. Then a breadth-first search from the entrance (walls
     * and wells block the path, loopholes teleport to their partner) checks
     * that every exit is reached.
     * @param grid the 2D grid of cell types, assumed rectangular and non-empty.
     * @param pairs the map of loophole positions to their partners.
     * @throws IllegalArgumentException if any rule is broken; the message says which.
     */
    private void validate(CellType[][] grid, Map<Position, Position> pairs) {
        int height = grid.length;
        int width = grid[0].length;

        // 1. size check
        if (height < MIN_MAZE_SIZE || height > MAX_MAZE_SIZE || width < MIN_MAZE_SIZE || width > MAX_MAZE_SIZE) {
            throw new IllegalArgumentException("Maze size must be between 8 and 40");
        }

        // 2. count entrances and exits, remember where S is
        int entrances = 0, exits = 0;
        int startRow = -1, startCol = -1;

        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if (grid[row][col] == CellType.ENTRANCE) {
                    entrances++;
                    startRow = row;
                    startCol = col;
                } else if (grid[row][col] == CellType.EXIT) {
                    exits++;
                }
            }
        }

        if (entrances != 1) {
            throw new IllegalArgumentException("Maze must have exactly one entrance, found " + entrances);
        }
        if (exits < 1) {
            throw new IllegalArgumentException("Maze must have at least one exit");
        }

        // 3. BFS from the entrance
        boolean[][] visited = new boolean[height][width];
        Queue<int[]> queue = new ArrayDeque<>();

        queue.add(new int[]{startRow, startCol});
        visited[startRow][startCol] = true;

        int[] dRow = {-1, 1, 0, 0};
        int[] dCol = {0, 0, -1, 1};

        while (!queue.isEmpty()) {
            int[] current = queue.poll();

            for (int d = 0; d < 4; d++) {
                int nRow = current[0] + dRow[d];
                int nCol = current[1] + dCol[d];

                if (nRow < 0 || nRow >= height || nCol < 0 || nCol >= width) continue;
                if (visited[nRow][nCol]) continue;
                if (grid[nRow][nCol] == CellType.WALL || grid[nRow][nCol] == CellType.WELL) continue;

                if (grid[nRow][nCol] == CellType.LOOPHOLE) {
                    Position source = new Position(nCol, nRow);   // Position is (column, row)
                    Position partner = pairs.get(source);

                    if (partner == null) {
                        throw new IllegalArgumentException("Loophole at " + source + " has no partner");
                    }

                    visited[nRow][nCol] = true;                   // mark the entry, don't explore from it
                    if (!visited[partner.y()][partner.x()]) {
                        visited[partner.y()][partner.x()] = true;
                        queue.add(new int[]{partner.y(), partner.x()});   // continue from the destination
                    }
                    continue;
                }

                visited[nRow][nCol] = true;
                queue.add(new int[]{nRow, nCol});
            }
        }

        // 4. every exit must have been visited
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if (grid[row][col] == CellType.EXIT && !visited[row][col]) {
                    throw new IllegalArgumentException("Exit at (" + col + ", " + row + ") is not reachable");
                }
            }
        }
    }
}