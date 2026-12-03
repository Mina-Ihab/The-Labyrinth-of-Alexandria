package com.alexu.cse223.labyrinth.domain.model.interfaces;
import com.alexu.cse223.labyrinth.domain.model.Maze;

import java.io.IOException;

/**
 * Represents a source of mazes, in any file format.
 * The game depends only on this interface, so a new format (for example JSON)
 * can be added by writing a new loader, without changing the code that uses it.
 */
public interface MazeSource {

    /**
     * Load a maze from a file and return it as a Maze object.
     * A successful return means the maze was read correctly and passed validation.
     * @param filename the path of the maze file to load.
     * @return the loaded maze, never null.
     * @throws IOException if the file cannot be read.
     * @throws IllegalArgumentException if the file content is not a valid maze.
     */
    Maze load(String filename) throws IOException;
}
