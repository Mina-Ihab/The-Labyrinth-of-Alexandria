package com.alexu.cse223.labyrinth.domain.model;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.interfaces.MazeSource;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Base class for all maze loaders, using the Template Method pattern.
 * The loading steps are fixed and always run in the same order:
 * parse the file into a grid, validate the grid, then build the Maze.
 * Subclasses only decide how to parse their own format, so the validation
 * is written once and cannot be skipped by any loader.
 */
public abstract class TemplateMazeLoader implements MazeSource {

    /**
     * Load a maze from a file: parse it, validate it, then build the maze.
     * This method is final so that no subclass can change the order of the steps
     * or skip the validation.
     * @param filename the path of the maze file to load.
     * @return a valid maze, never null.
     * @throws IllegalArgumentException if the parsed grid is not a valid maze.
     */
    @Override
    public final Maze load(String filename) {
        CellType[][] grid = parse(filename);
        validate(grid);
        return new Maze(grid[0].length, grid.length, grid, Loophole);
    }

    /**
     * Read a file in a specific format and convert it into a grid of cells.
     * Implementations only translate the format; they do not check the rules
     * of the game, because load(String) does that afterward.
     * @param filename the path of the maze file to read.
     * @return the 2D grid of cell types, indexed as grid[row][column].
     * @throws IllegalArgumentException if the content has rows of different
     * lengths or an unknown cell symbol.
     * @throws RuntimeException if the file cannot be read.
     */
    protected abstract CellType[][] parse(String filename);



    /**
     * Check that the grid forms a playable maze, and throw an exception if not.
     * It checks the size (8 to 40 in both directions), that there is exactly one
     * entrance, at least one exit, and an even number of loopholes (they come in
     * pairs). Then it runs a breadth-first search from the entrance and checks
     * that every exit was reached.
     * A normal return means the maze is valid, so this method returns nothing.
     * @param grid the 2D grid of cell types to check, assumed rectangular and non-empty.
     * @throws IllegalArgumentException if any of the rules above is broken;
     * the message says which rule failed.
     */
    private void validate(CellType[][] grid) {
        int height = grid.length;
        int width = grid[0].length;
        final int MIN_MAZE_SIZE = 8;
        final int MAX_MAZE_SIZE = 40;
        // 1. size check
        if (height < MIN_MAZE_SIZE || height > MAX_MAZE_SIZE || width < MIN_MAZE_SIZE || width > MAX_MAZE_SIZE) {
            throw new IllegalArgumentException("Maze size must be between 8 and 40");
        }

        // 2. count the special cells and remember where S is
        int entrances = 0, exits = 0, loopholes = 0;
        int startX = -1, startY = -1;

        for (int x = 0; x < height; x++) {
            for (int y = 0; y < width; y++) {
                if (grid[x][y] == CellType.ENTRANCE) {
                    entrances++;
                    startX = x;
                    startY = y;
                }
                else if (grid[x][y] == CellType.EXIT) {
                    exits++;
                }
                else if (grid[x][y] == CellType.LOOPHOLE) {
                    loopholes++;
                }
            }
        }

        if (entrances != 1) {
            throw new IllegalArgumentException("Maze must have exactly one entrance, found " + entrances);
        }
        if (exits < 1) {
            throw new IllegalArgumentException("Maze must have at least one exit");
        }
        if (loopholes % 2 != 0) {
            throw new IllegalArgumentException("Loopholes must come in pairs, found " + loopholes);
        }

        // 3. BFS from the entrance
        boolean[][] visited = new boolean[height][width];
        Queue<int[]> queue = new ArrayDeque<>();

        queue.add(new int[]{startX, startY});
        visited[startX][startY] = true;

        int[] dx = {-1, 1, 0, 0};
        int[] dy = {0, 0, -1, 1};

        while (!queue.isEmpty()) {
            int[] current = queue.poll();

            for (int d = 0; d < 4; d++) {
                int nx = current[0] + dx[d];
                int ny = current[1] + dy[d];

                if (nx < 0 || nx >= height || ny < 0 || ny >= width) continue;
                if (visited[nx][ny]) continue;
                if (grid[nx][ny] == CellType.WALL ||grid[nx][ny] == CellType.WELL ) continue;
                if (grid[nx][ny] == CellType.LOOPHOLE) {
                    int[] partner = Loophole.partner((nx,ny));   // partner cell of this loophole
                    if (!visited[partner[0]][partner[1]]) {
                        visited[partner[0]][partner[1]] = true;
                        queue.add(partner);
                    }
                }
                visited[nx][ny] = true;
                queue.add(new int[]{nx, ny});
            }
        }

        // 4. every exit must have been visited
        for (int x = 0; x < height; x++) {
            for (int y = 0; y < width; y++) {
                if (grid[x][y] == CellType.EXIT && !visited[x][y]) {
                    throw new IllegalArgumentException("Exit at (" + x + ", " + y + ") is not reachable");
                }
            }
        }
    }
}