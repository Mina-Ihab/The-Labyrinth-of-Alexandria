package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.interfaces.MazeSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Loads a maze from a plain text file, where each character is one cell.
 * Symbols: '#' wall, '.' floor, 'S' entrance, 'E' exit, 'W' well, 'L' loophole.
 * It only reads the file; the game rules are checked by TemplateMazeLoader.
 */
public class TextMazeLoader extends TemplateMazeLoader {

    /**
     * Read a text file and convert each character into a cell type.
     * The width of the maze is the length of the first line, and every other
     * line must have the same length.
     * @param filename the path of the text file to read.
     * @return the 2D grid of cell types, indexed as grid[row][column].
     * @throws IllegalArgumentException if a line has a different length from the
     * first line, or if a character is not a known cell symbol.
     * @throws RuntimeException if the file cannot be read.
     */
    @Override
    public CellType[][] parse(String filename) {
        CellType[][] maze = null;

        try {
            List<String> lines = Files.readAllLines(Paths.get(filename));
            int  row = lines.size();
            int  col = lines.get(0).length();
            maze = new CellType[row][col];
            for (int i = 0; i < row; i++) {
                if (lines.get(i).length() != col) {
                    throw new IllegalArgumentException("Row " + i + " has wrong length");
                }
                for (int j = 0; j < col; j++) {
                    maze[i][j] = toCell(lines.get(i).charAt(j));
                }
            }
        }
        catch (IOException e) {
            throw new RuntimeException("Failed to load maze from " + filename, e);
        }

        return maze;
    }

    /**
     * Translate one text symbol into its cell type.
     * @param s the character read from the file.
     * @return the cell type that the symbol represents.
     * @throws IllegalArgumentException if the symbol is not one of
     * '#', '.', 'S', 'E', 'W' or 'L'.
     */
    private CellType toCell(char s) {
        switch (s) {
            case '#':
                return CellType.WALL;
            case '.':
                return CellType.FLOOR;
            case 'S':
                return CellType.ENTRANCE;
            case 'E':
                return CellType.EXIT;
            case 'W':
                return CellType.WELL;
            case 'L':
                return CellType.LOOPHOLE;
            default:
                throw new IllegalArgumentException("Unknown maze cell: " + s);
        }
    }
}