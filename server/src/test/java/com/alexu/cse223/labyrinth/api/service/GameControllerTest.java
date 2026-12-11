package com.alexu.cse223.labyrinth.api.service;

import com.alexu.cse223.labyrinth.api.dto.GameStateDTO;
import com.alexu.cse223.labyrinth.api.dto.GameSummaryDTO;
import com.alexu.cse223.labyrinth.api.dto.HudDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeInfoDTO;
import com.alexu.cse223.labyrinth.api.dto.MoveResponseDTO;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link WebMvcTest} slice tests for {@link GameController} and {@link ApiExceptionHandler},
 * verifying REST endpoints, JSON contracts, and 400/404/409 error mappings.
 */
@WebMvcTest(GameController.class)
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameFacade gameFacade;

    private GameStateDTO sampleState(String gameId, GameStatus status, int turn, List<String> events) {
        return sampleState(gameId, status, turn, events, false);
    }

    private GameStateDTO sampleState(
            String gameId, GameStatus status, int turn, List<String> events, boolean fogOfWar) {
        boolean[][] revealedCells = new boolean[8][8];
        for (boolean[] row : revealedCells) {
            Arrays.fill(row, true);
        }
        return new GameStateDTO(
                gameId,
                "maze-1",
                status,
                Level.EASY,
                3,
                turn,
                0,
                0L,
                0,
                42L,
                new Position(1, 1),
                List.of(new Position(4, 4)),
                List.of(),
                events,
                fogOfWar,
                revealedCells
        );
    }

    @Test
    /**
     * Verifies the maze catalog endpoint returns an HTTP 200 response.
     */
    void listMazesReturnsOkWithCatalog() throws Exception {
        when(gameFacade.listMazes()).thenReturn(List.of(new MazeInfoDTO("maze-1", 8, 8)));

        mockMvc.perform(get("/api/mazes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("maze-1"))
                .andExpect(jsonPath("$[0].width").value(8));
    }

    @Test
    /**
     * Verifies a valid game creation request returns HTTP 201.
     */
    void startGameReturnsCreated() throws Exception {
        when(gameFacade.startGame(any()))
                .thenReturn(sampleState("g-1", GameStatus.PLAYING, 0, List.of(), true));

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"playerName":"Justin","mazeId":"maze-1","level":"EASY","seed":42,"fogOfWar":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value("g-1"))
                .andExpect(jsonPath("$.status").value("PLAYING"))
                .andExpect(jsonPath("$.fogOfWar").value(true))
                .andExpect(jsonPath("$.revealedCells[1][1]").value(true));

        org.mockito.ArgumentCaptor<StartGameRequest> requestCaptor =
                org.mockito.ArgumentCaptor.forClass(StartGameRequest.class);
        org.mockito.Mockito.verify(gameFacade).startGame(requestCaptor.capture());
        org.junit.jupiter.api.Assertions.assertTrue(requestCaptor.getValue().fogOfWar());
    }

    @Test
    /**
     * Verifies a move response contains the updated game state and HUD.
     */
    void moveGameReturnsUpdatedStateAndHud() throws Exception {
        GameStateDTO state = sampleState("g-1", GameStatus.PLAYING, 1, List.of("HERO_MOVED: (2, 1)"));
        HudDTO hud = new HudDTO(3, new Position(2, 1), 1, 90.0, 0, Level.EASY);
        when(gameFacade.moveGame(eq("g-1"), any())).thenReturn(new MoveResponseDTO(state, hud));

        mockMvc.perform(post("/api/games/g-1/moves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameState.turn").value(1))
                .andExpect(jsonPath("$.gameState.events[0]").value("HERO_MOVED: (2, 1)"))
                .andExpect(jsonPath("$.hud.bearing").value(90.0));
    }

    @Test
    /**
     * Verifies the dedicated HUD endpoint returns the projected HUD DTO.
     */
    void getHudReturnsHudDto() throws Exception {
        when(gameFacade.getHud("g-1"))
                .thenReturn(new HudDTO(3, new Position(1, 1), 0, 45.0, 0, Level.MEDIUM));

        mockMvc.perform(get("/api/games/g-1/hud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lives").value(3))
                .andExpect(jsonPath("$.level").value("MEDIUM"));
    }

    @Test
    /**
     * Verifies maze detail and difficulty-level endpoints.
     */
    void getMazeAndLevelsReturnCatalogData() throws Exception {
        CellType[][] cells = new CellType[8][8];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                cells[y][x] = CellType.FLOOR;
            }
        }
        when(gameFacade.getMaze("maze-1"))
                .thenReturn(new MazeDTO("maze-1", 8, 8, cells));
        when(gameFacade.listLevels()).thenReturn(List.of(Level.EASY, Level.MEDIUM, Level.HARD));

        mockMvc.perform(get("/api/mazes/maze-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("maze-1"))
                .andExpect(jsonPath("$.width").value(8));

        mockMvc.perform(get("/api/levels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("EASY"));
    }

    @Test
    /**
     * Verifies single-game retrieval and status-filtered game listing.
     */
    void getGameAndListGamesReturnGameData() throws Exception {
        when(gameFacade.getGame("g-1"))
                .thenReturn(sampleState("g-1", GameStatus.PLAYING, 3, List.of()));
        when(gameFacade.listGames(GameStatus.PLAYING))
                .thenReturn(List.of(new GameSummaryDTO(
                        "g-1", "Mina", "maze-1", Level.EASY,
                        GameStatus.PLAYING, 3, 3, 1)));

        mockMvc.perform(get("/api/games/g-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turn").value(3));

        mockMvc.perform(get("/api/games").queryParam("status", "PLAYING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gameId").value("g-1"));
    }

    @Test
    /**
     * Verifies restart restores a playable session and returns turn zero.
     */
    void restartGameReturnsResetState() throws Exception {
        when(gameFacade.restartGame("g-1"))
                .thenReturn(sampleState("g-1", GameStatus.PLAYING, 0, List.of()));

        mockMvc.perform(post("/api/games/g-1/restart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turn").value(0));
    }

    @Test
    /**
     * Verifies the delete endpoint returns HTTP 204.
     */
    void deleteGameReturnsNoContent() throws Exception {
        doNothing().when(gameFacade).deleteGame("g-1");

        mockMvc.perform(delete("/api/games/g-1"))
                .andExpect(status().isNoContent());
    }

    @Test
    /**
     * Verifies illegal move, not-found, and finished-game HTTP mappings.
     */
    void illegalMoveReturns400NotFoundReturns404FinishedReturns409() throws Exception {
        when(gameFacade.moveGame(eq("g-wall"), any()))
                .thenThrow(new IllegalMoveException("Cannot move into wall"));
        when(gameFacade.getGame("missing"))
                .thenThrow(new NotFoundException("Game not found"));
        when(gameFacade.moveGame(eq("g-done"), any()))
                .thenThrow(new GameFinishedException("Game already won"));

        mockMvc.perform(post("/api/games/g-wall/moves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"UP"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cannot move into wall"));

        mockMvc.perform(get("/api/games/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Game not found"));

        mockMvc.perform(post("/api/games/g-done/moves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Game already won"));
    }
}
