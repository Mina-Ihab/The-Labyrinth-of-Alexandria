package com.alexu.cse223.labyrinth.domain.model.exceptions;

/**
 * Exception thrown when the user try to do an illegal move.
 */
public class IllegalMoveException extends RuntimeException {

    /**
     * Construct a IllegalMoveException with a specific message.
     * @param message the explanation of why the movement is not legal.
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}