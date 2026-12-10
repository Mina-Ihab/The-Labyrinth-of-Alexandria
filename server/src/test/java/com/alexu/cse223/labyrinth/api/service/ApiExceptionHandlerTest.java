package com.alexu.cse223.labyrinth.api.service;

import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * JUnit 5 unit tests for API exception-to-HTTP-status mappings.
 */
class ApiExceptionHandlerTest {

    private ApiExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ApiExceptionHandler();
    }

    @Test
    /**
     * Verifies domain exceptions are mapped to HTTP 400, 404, and 409.
     */
    void mapsIllegalMoveNotFoundAndFinishedExceptions() {
        ResponseEntity<com.alexu.cse223.labyrinth.api.dto.ErrorDTO> illegal =
                handler.handleIllegalMoveException(new IllegalMoveException("Wall"));
        assertEquals(HttpStatus.BAD_REQUEST, illegal.getStatusCode());

        ResponseEntity<com.alexu.cse223.labyrinth.api.dto.ErrorDTO> missing =
                handler.handleNotFoundException(new NotFoundException("Missing"));
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());

        ResponseEntity<com.alexu.cse223.labyrinth.api.dto.ErrorDTO> finished =
                handler.handleGameFinishedException(new GameFinishedException("Done"));
        assertEquals(HttpStatus.CONFLICT, finished.getStatusCode());
    }

    @Test
    /**
     * Verifies invalid arguments and unexpected server failures are mapped.
     */
    void mapsIllegalArgumentAndUnexpectedException() {
        ResponseEntity<com.alexu.cse223.labyrinth.api.dto.ErrorDTO> illegal =
                handler.handleIllegalArgument(new IllegalArgumentException("Bad input"));
        assertEquals(HttpStatus.BAD_REQUEST, illegal.getStatusCode());
        assertEquals("Bad input", illegal.getBody().message());

        ResponseEntity<com.alexu.cse223.labyrinth.api.dto.ErrorDTO> unexpected =
                handler.handleUnexpectedException(new RuntimeException("secret"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, unexpected.getStatusCode());
        assertEquals("INTERNAL_SERVER_ERROR", unexpected.getBody().error());
    }

    @Test
    /**
     * Verifies malformed JSON and query parameter mismatch responses.
     */
    void mapsUnreadableBodyAndGenericRequestException() {
        HttpMessageNotReadableException unreadable =
                mock(HttpMessageNotReadableException.class);
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleUnreadableBody(unreadable).getStatusCode());

        MethodArgumentTypeMismatchException mismatch =
                mock(MethodArgumentTypeMismatchException.class);
        when(mismatch.getName()).thenReturn("status");
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleTypeMismatch(mismatch).getStatusCode());
    }
}
