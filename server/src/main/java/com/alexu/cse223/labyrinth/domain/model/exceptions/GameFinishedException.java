package com.alexu.cse223.labyrinth.domain.model.exceptions;

/**
 * Exception thrown when the user try to do an operation
 * after the game has finished.
 */
public class GameFinishedException extends RuntimeException {

    /**
     * Construct a GameFinishedException with a specific message.
     * @param message the explanation of why the operation is not allowed.
     */
    public GameFinishedException(String message) {
        super(message);
    }
}