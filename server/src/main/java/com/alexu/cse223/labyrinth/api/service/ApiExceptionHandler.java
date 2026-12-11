package com.alexu.cse223.labyrinth.api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.alexu.cse223.labyrinth.api.dto.ErrorDTO;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Converts an illegal game move into a client error response.
     *
     * @param exception reason the move could not be completed
     * @return a 400 response with the API error body
     */
    @ExceptionHandler(IllegalMoveException.class)
    public ResponseEntity<ErrorDTO> handleIllegalMoveException(IllegalMoveException exception) {
        return build(HttpStatus.BAD_REQUEST, "ILLEGAL_MOVE", exception.getMessage());
    }

    /**
     * Converts an attempt to move a finished game into a conflict response.
     *
     * @param exception reason the game no longer accepts moves
     * @return a 409 response with the API error body
     */
    @ExceptionHandler(GameFinishedException.class)
    public ResponseEntity<ErrorDTO> handleGameFinishedException(GameFinishedException exception) {
        return build(HttpStatus.CONFLICT, "GAME_FINISHED", exception.getMessage());
    }

    /**
     * Reports a missing game or maze addressed by URL.
     *
     * @param exception description of the missing resource
     * @return a 404 response with the API error body
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorDTO> handleNotFoundException(NotFoundException exception) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", exception.getMessage());
    }

    /**
     * Converts DTO constraint violations into a readable client error.
     *
     * @param exception validation failures from a request body
     * @return a 400 response naming the first invalid field
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDTO> handleValidationException(
            MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": "
                        + (error.getDefaultMessage() == null
                        ? "is invalid"
                        : error.getDefaultMessage()))
                .orElse("Request validation failed.");
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }

    /**
     * Handles malformed JSON and JSON values that cannot be converted to DTO fields.
     *
     * @param exception parsing or conversion failure
     * @return a 400 response without exposing parser internals
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDTO> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Malformed or invalid request body.");
    }

    /**
     * Handles query parameters that cannot be converted to the requested type.
     *
     * @param exception parameter conversion failure
     * @return a 400 response naming the invalid parameter
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDTO> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {
        return build(
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                "Invalid value for parameter '" + exception.getName() + "'."
        );
    }

    /**
     * Converts invalid argument errors into a client error response.
     *
     * @param exception reason the supplied value is invalid
     * @return a 400 response with the API error body
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorDTO> handleIllegalArgument(IllegalArgumentException exception) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", exception.getMessage());
    }

    /**
     * Handles requests to unknown API URLs with a structured 404 response.
     *
     * @param exception Spring MVC's missing route/resource exception
     * @return a 404 response with the API error body
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ErrorDTO> handleMissingEndpoint(Exception exception) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", "Endpoint not found.");
    }

    /**
     * Handles unsupported HTTP methods on valid endpoints with a structured 405 response.
     *
     * @param exception Spring MVC's method-not-supported exception
     * @return a 405 response with the API error body
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDTO> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", exception.getMessage());
    }

    /**
     * Handles unsupported Content-Type headers with a structured 415 response.
     *
     * @param exception Spring MVC's unsupported media type exception
     * @return a 415 response with the API error body
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorDTO> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", exception.getMessage());
    }

    /**
     * Logs unexpected failures while returning a generic message to the client.
     *
     * @param exception unexpected server-side failure
     * @return a 500 response without a stack trace or internal details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> handleUnexpectedException(Exception exception) {
        logger.error("Unhandled API exception", exception);
        return build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred."
        );
    }

    /**
     * Builds the shared error response body used by all handlers.
     *
     * @param status HTTP status for the response
     * @param code stable error code for the client
     * @param message safe description of the error
     * @return response containing the status and error details
     */
    private ResponseEntity<ErrorDTO> build(HttpStatus status, String code, String message) {
        // Exception messages may be null or blank; keep the error response useful.
        String safeMessage = message == null || message.isBlank() ? status.getReasonPhrase() : message;
        return ResponseEntity.status(status).body(new ErrorDTO(status.value(), code, safeMessage));
    }
}

