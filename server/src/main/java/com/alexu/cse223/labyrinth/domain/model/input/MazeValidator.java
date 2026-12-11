package com.alexu.cse223.labyrinth.domain.model.input;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;

/**
 * Validates maze dimensions, markers, and reachability.
 */
public class MazeValidator {
    private static final int MIN_MAZE_SIZE = 8;
    private static final int MAX_MAZE_SIZE = 40;

    /**
     * Checks maze dimensions, required markers, and reachability from the entrance.
     * @param grid the rectangular grid of maze cells.
     * @param pairs each loophole position mapped to its partner.
     * @throws IllegalArgumentException if the maze is invalid.
     */
    public void validate(CellType[][] grid, Map<Position, Position> pairs) {
        int height = grid.length;
        int width = grid[0].length;

        // 1. size check
        if (height < MIN_MAZE_SIZE || height > MAX_MAZE_SIZE
                || width < MIN_MAZE_SIZE || width > MAX_MAZE_SIZE) {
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
        // visited[r][c] tracks cells whose neighbors have been queued for exploration.
        // enteredLoophole[r][c] tracks loopholes we have already stepped into to teleport.
        boolean[][] visited = new boolean[height][width];
        boolean[][] enteredLoophole = new boolean[height][width];
        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startRow, startCol});
        visited[startRow][startCol] = true;

        int[] dRow = {-1, 1, 0, 0};
        int[] dCol = {0, 0, -1, 1};

        while (!queue.isEmpty()) {
            int[] current = queue.poll();

            for (int direction = 0; direction < 4; direction++) {
                int nextRow = current[0] + dRow[direction];
                int nextCol = current[1] + dCol[direction];

                if (nextRow < 0 || nextRow >= height || nextCol < 0 || nextCol >= width) continue;
                if (grid[nextRow][nextCol] == CellType.WALL || grid[nextRow][nextCol] == CellType.WELL) continue;

                if (grid[nextRow][nextCol] == CellType.LOOPHOLE) {
                    if (enteredLoophole[nextRow][nextCol]) continue;
                    Position source = new Position(nextCol, nextRow); // Position is (column, row).
                    Position partner = pairs.get(source);
                    if (partner == null) {
                        throw new IllegalArgumentException("Loophole at " + source + " has no partner");
                    }

                    enteredLoophole[nextRow][nextCol] = true;
                    if (!visited[partner.y()][partner.x()]) {
                        visited[partner.y()][partner.x()] = true;
                        // Continue the search from the paired destination.
                        queue.add(new int[]{partner.y(), partner.x()});
                    }
                    continue;
                }

                if (visited[nextRow][nextCol]) continue;
                visited[nextRow][nextCol] = true;
                queue.add(new int[]{nextRow, nextCol});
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
