package com.alexu.cse223.labyrinth.domain.model.input;

import com.alexu.cse223.labyrinth.domain.model.Maze;

/**
 * Coordinates text parsing and maze validation before returning a playable maze.
 */
public class TextMazeLoader implements MazeSource {
    private final TextMazeParser parser = new TextMazeParser();
    private final MazeValidator validator = new MazeValidator();

    /**
     * Loads, parses, validates, and builds a maze from the text file.
     * @param filename the path to the text maze file.
     * @return the validated maze.
     */
    @Override
    public Maze load(String filename) {
        ParsedMaze parsed = parser.parse(filename);
        validator.validate(parsed.grid(), parsed.pairs());
        return new Maze(parsed.grid()[0].length, parsed.grid().length,
                parsed.grid(), parsed.pairs());
    }
}