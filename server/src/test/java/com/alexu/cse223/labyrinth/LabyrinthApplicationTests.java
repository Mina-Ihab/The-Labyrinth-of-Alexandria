package com.alexu.cse223.labyrinth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LabyrinthApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void fogOfWarFlowsThroughStartMoveAndRestartEndpoints() throws Exception {
		MvcResult startResult = mockMvc.perform(post("/api/games")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"playerName":"Fog integration","mazeId":"maze-1","level":"EASY","seed":42,"fogOfWar":true}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.fogOfWar").value(true))
				.andExpect(jsonPath("$.revealedCells[0][3]").value(false))
				.andReturn();

		Matcher gameIdMatcher = Pattern.compile("\"gameId\"\\s*:\\s*\"([^\"]+)\"")
				.matcher(startResult.getResponse().getContentAsString());
		assertTrue(gameIdMatcher.find(), "The created game response must include its game ID");
		String gameId = gameIdMatcher.group(1);

		try {
			mockMvc.perform(post("/api/games/{id}/moves", gameId)
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"direction":"RIGHT"}
									"""))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.gameState.turn").value(1))
					.andExpect(jsonPath("$.gameState.fogOfWar").value(true))
					.andExpect(jsonPath("$.gameState.revealedCells[1][2]").value(true));

			mockMvc.perform(post("/api/games/{id}/restart", gameId))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.turn").value(0))
					.andExpect(jsonPath("$.fogOfWar").value(true))
					.andExpect(jsonPath("$.revealedCells[0][3]").value(false));
		} finally {
			mockMvc.perform(delete("/api/games/{id}", gameId))
					.andExpect(status().isNoContent());
		}
	}
}
