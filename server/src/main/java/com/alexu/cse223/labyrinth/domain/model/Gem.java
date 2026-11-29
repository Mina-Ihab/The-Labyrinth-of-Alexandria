package com.alexu.cse223.labyrinth.domain.model;

/**
 * Represents the gem class, that holds the gem's spawning position.
 */
public class Gem {
    private final Position position;

    /**
     * Construct the gem, with its spawning position.
     * @param gemPos the spawning position of the gem.
     * @throws IllegalArgumentException when the position is null value.
     */
    public Gem(Position gemPos) {
        if (gemPos == null) {
            throw new IllegalArgumentException("Positions must be a non null value.");
        }

        this.position = gemPos;
    }

    /**
     * @return the gem's position.
     */
    public Position getPosition() {
        return this.position;
    }
}
