package com.alexu.cse223.labyrinth.api.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
class ApiErrorResponseMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private Object gameServicePlaceholder;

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
        mockMvc.perform(get("/api/games/{id}", "non-existent-id")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void whenRequestConflictsWithState_returns409Conflict() throws Exception {
        String conflictPayload = """
                {
                  "direction": "NORTH"
                }
                """;

        mockMvc.perform(post("/api/games/{id}/move", "conflict-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictPayload))
                .andExpect(status().isConflict());
    }
}