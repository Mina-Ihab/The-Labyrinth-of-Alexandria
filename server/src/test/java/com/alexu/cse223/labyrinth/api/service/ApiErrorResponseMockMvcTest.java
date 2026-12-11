package com.alexu.cse223.labyrinth.api.service;

import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Slice tests verifying that {@link ApiExceptionHandler} maps validation,
 * missing-resource, and finished-game errors to 400, 404, and 409 responses.
 */
@WebMvcTest(GameController.class)
class ApiErrorResponseMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameFacade gameFacade;

    @Test
    void whenRequestPayloadIsInvalid_returns400BadRequest() throws Exception {
        String invalidJson = """
                {
                  "playerName": ""
                }
                """;

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void whenResourceDoesNotExist_returns404NotFound() throws Exception {
        when(gameFacade.getGame("non-existent-id"))
                .thenThrow(new NotFoundException("Game not found: non-existent-id"));

        mockMvc.perform(get("/api/games/{id}", "non-existent-id")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void whenRequestConflictsWithState_returns409Conflict() throws Exception {
        when(gameFacade.moveGame(eq("conflict-id"), any()))
                .thenThrow(new GameFinishedException("Game is already finished."));

        String conflictPayload = """
                {
                  "direction": "UP"
                }
                """;

        mockMvc.perform(post("/api/games/{id}/moves", "conflict-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictPayload))
                .andExpect(status().isConflict());
    }

    @Test
    void whenEndpointDoesNotExist_returns404NotFound() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void whenHttpMethodIsUnsupported_returns405MethodNotAllowed() throws Exception {
        mockMvc.perform(get("/api/games/some-id/moves"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void whenContentTypeIsUnsupported_returns415UnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("playerName=Justin"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
