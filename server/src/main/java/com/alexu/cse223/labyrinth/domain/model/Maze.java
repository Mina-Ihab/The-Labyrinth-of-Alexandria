package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a maze as a 2D grid of cells.
 * Each cell is represented as an enumerator of CellType.
 * The maze provides operations for checking cells, locating entrance and exits,
 * check if the player is able to walk, and identify the loophole partner.
 */
public class Maze {
    private static final int MIN_MAZE_SIZE = 8;
    private static final int MAX_MAZE_SIZE = 40;

    private final int width;
    private final int height;
    private final CellType[][] cells;
    private final Map<Position, Position> loopholePairs;

    /**
     * Construct a maze with specific dimensions, cells, and loophole pairs map.
     * @param w the width of the maze (number of columns).
     * @param h the height of the maze (number of rows).
     * @param cells the 2D arrays containing the cell types.
     * @param loopholePairs the map that connect the loophole with its pair.
     * @throws IllegalArgumentException if the arguments is not satisfying the requirements.
     */
    public Maze(int w, int h, CellType[][] cells, Map<Position, Position> loopholePairs) {

        // Validating the argument
        if ((w < MIN_MAZE_SIZE || h < MIN_MAZE_SIZE) ||
                (w > MAX_MAZE_SIZE || h > MAX_MAZE_SIZE)) {
            throw new IllegalArgumentException("Maze dimensions must be (8 ≤ W,H ≤ 40).");
        }

        if (cells == null || loopholePairs == null) {
            throw new IllegalArgumentException("Maze data cannot be null.");
        }

        if (cells.length != h) {
            throw new IllegalArgumentException("Invalid number of rows.");
        }

        for (CellType[] row : cells) {
            if (row == null || row.length != w) {
                throw new IllegalArgumentException("Invalid number of columns.");
            }
        }

        this.width = w;
        this.height = h;

        this.cells = new CellType[h][w];

        // Cloning each row from the cells (argument) to the maze attribute
        for (int row = 0; row < h; row++) {
            this.cells[row] = cells[row].clone();
        }

        // Cloning the loopholePairs map into the maze attribute
        this.loopholePairs = new HashMap<>(loopholePairs);
    }

    /**
     * Return the type of the cell at a specific position.
     * @param position the position of the cell to get its type.
     * @return the type of the cell.
     */
    public CellType cellAt(Position position) {

        if (!isWithinBounds(position)) {
            return null;
        }

        return cells[position.y()][position.x()];
    }

    /**
     * Loop throw all the cells and return the position of the entrance.
     * @return the position of the entrance.
     * @throws IllegalStateException when there is no entrance in the maze.
     */
    public Position entrance() {
        int entranceRow;
        int entranceCol;

        for (entranceRow = 0; entranceRow < this.height; entranceRow++) {
            for (entranceCol = 0; entranceCol < this.width; entranceCol++) {
                if (cellAt(new Position(entranceCol, entranceRow)) == CellType.ENTRANCE) {
                    return new Position(entranceCol, entranceRow);
                }
            }
        }

        throw new IllegalStateException("Maze has no entrance.");
    }

    /**
     * Loop throw all the cells and return a list of positions of all the exits.
     * @return the positions list of the exits.
     * @throws IllegalStateException when there is no exit in the maze.
     */
    public List<Position> exits() {
        int entranceRow;
        int entranceCol;

        List<Position> exitsList = new ArrayList<>();

        for (entranceRow = 0; entranceRow < this.height; entranceRow++) {
            for (entranceCol = 0; entranceCol < this.width; entranceCol++) {
                if (cellAt(new Position(entranceCol, entranceRow)) == CellType.EXIT) {
                    exitsList.add(new Position(entranceCol, entranceRow));
                }
            }
        }

        if (exitsList.isEmpty()) {
            throw new IllegalStateException("Maze has no exits.");
        }

        return exitsList;
    }

    /**
     * Return the position of the other pair of specified loophole position.
     * @param loopholePosition the position of one loophole.
     * @return the other pair of the loophole's position.
     */
    public Position loopholePartner(Position loopholePosition) {

        if (!isWithinBounds(loopholePosition)) {
            return null;
        }

        if (cellAt(loopholePosition) != CellType.LOOPHOLE) {
            return null;
        }

        return loopholePairs.get(loopholePosition);
    }

    /**
     * Check whether the player can walk to a specified position.
     * @param position the position of the cell.
     * @return True if the player can walk to that cell, otherwise False
     */
    public boolean isWalkable(Position position) {

        if (!isWithinBounds(position)) {
            return false;
        }

        CellType cellType = cellAt(position);
        return (
                cellType == CellType.ENTRANCE ||
                cellType == CellType.FLOOR ||
                cellType == CellType.WELL ||
                cellType == CellType.EXIT ||
                cellType == CellType.LOOPHOLE
        );
    }

    /**
     * @return the maze's width.
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * @return the maze's height.
     */
    public int getHeight() {
        return this.height;
    }

    /**
     * Check whether a specified position is in the boundaries of the maze.
     * @param position represents the position to be checked.
     * @return True if the position is inside the boundary,
     * Otherwise False if it is outside or position is null.
     */
    public boolean isWithinBounds(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        int row = position.y();
        int col = position.x();

        return row >= 0 && row < this.height && col >= 0 && col < this.width;
    }

}
