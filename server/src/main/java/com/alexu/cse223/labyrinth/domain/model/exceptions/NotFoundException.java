package com.alexu.cse223.labyrinth.domain.model.exceptions;

public class NotFoundException extends RuntimeException {

    /**
     * Construct a NotFoundException with a specific message.
     * @param message the explanation of why the requested resource is not found.
     */
    public NotFoundException(String message) {
        super(message);
    }
    
}
