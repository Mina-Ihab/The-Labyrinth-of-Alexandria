package com.alexu.cse223.labyrinth.api.service;

import com.alexu.cse223.labyrinth.api.dto.*;
import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import com.alexu.cse223.labyrinth.repository.GameRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * JUnit 5 unit tests for {@link GameFacade}.
 * Mockito mocks the registry so each facade operation is tested independently.
 */
@ExtendWith(MockitoExtension.class)
class GameFacadeTest {

    @Mock
    private GameRegistry registry;

    private GameFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GameFacade(registry);
    }

    private Maze createMaze() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                cells[y][x] = (x == 0 || y == 0 || x == size - 1 || y == size - 1)
                        ? CellType.WALL
                        : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][6] = CellType.EXIT;
        return new Maze(size, size, cells, Map.of());
    }

    private GameSession createSession(String id) {
        return createSession(id, false);
    }

    private GameSession createSession(String id, boolean fogOfWar) {
        Maze maze = createMaze();
        return new GameSessionBuilder()
                .gameId(id)
                .playerName("Mina")
                .mazeId("maze-1")
                .maze(maze)
                .level(Level.EASY)
                .seed(42L)
                .fogOfWar(fogOfWar)
                .build();
    }

    @Test
    /**
     * Verifies maze catalog summaries and full maze DTO conversion.
     */
    void listMazesAndGetMazeUseRegistryCatalog() {
        Maze maze = createMaze();
        when(registry.listMazeIds()).thenReturn(Set.of("maze-1"));
        when(registry.getMaze("maze-1")).thenReturn(maze);

        assertEquals(1, facade.listMazes().size());
        assertEquals("maze-1", facade.listMazes().get(0).id());

        MazeDTO dto = facade.getMaze("maze-1");
        assertEquals("maze-1", dto.id());
        assertEquals(8, dto.width());
        assertEquals(8, dto.height());
        assertEquals(CellType.ENTRANCE, dto.cells()[1][1]);
    }

    @Test
    /**
     * Verifies that every supported difficulty level is exposed.
     */
    void listLevelsReturnsEveryDifficulty() {
        assertEquals(List.of(Level.values()), facade.listLevels());
    }

    @Test
    /**
     * Verifies successful session creation and unknown-maze conversion.
     */
    void startGameSavesNewSessionOrRejectsUnknownMaze() {
        Maze maze = createMaze();
        when(registry.getMaze("maze-1")).thenReturn(maze);

        GameStateDTO state = facade.startGame(
                new StartGameRequest("Mina", "maze-1", Level.EASY, 42L, true));

        assertNotNull(state.gameId());
        assertEquals("maze-1", state.mazeId());
        assertTrue(state.fogOfWar());
        assertFalse(state.revealedCells()[6][6]);
        verify(registry).saveGame(any(GameSession.class));

        when(registry.getMaze("missing"))
                .thenThrow(new NotFoundException("Maze not found"));

        assertThrows(IllegalArgumentException.class, () ->
                facade.startGame(new StartGameRequest("Mina", "missing", Level.EASY, 42L)));
    }

    @Test
    /**
     * Verifies game retrieval, movement, event draining, and HUD projection.
     */
    void getGameMoveGameAndGetHudUseSavedSession() {
        GameSession session = createSession("game-1");
        when(registry.getGame("game-1")).thenReturn(session);

        assertEquals("game-1", facade.getGame("game-1").gameId());

        MoveResponseDTO moved = facade.moveGame(
                "game-1", new MoveRequest(Direction.RIGHT));
        assertEquals(1, moved.gameState().turn());
        assertEquals(Position.class, moved.hud().position().getClass());

        HudDTO hud = facade.getHud("game-1");
        assertEquals(3, hud.lives());
        assertEquals(0, hud.gems());
    }

    @Test
    /**
     * Verifies restart, deletion, and status-filtered game listing.
     */
    void restartPreservesConfigurationAndSaveDeletesListGames() {
        GameSession session = createSession("game-1", true);
        when(registry.getGame("game-1")).thenReturn(session);

        GameStateDTO restarted = facade.restartGame("game-1");
        assertEquals("game-1", restarted.gameId());
        assertEquals(0, restarted.turn());
        assertTrue(restarted.fogOfWar());
        verify(registry).saveGame(any(GameSession.class));

        facade.deleteGame("game-1");
        verify(registry).removeGame("game-1");

        when(registry.listGames()).thenReturn(List.of(session));
        assertEquals(1, facade.listGames(null).size());
        assertEquals(1, facade.listGames(GameStatus.PLAYING).size());
        assertEquals(0, facade.listGames(GameStatus.WON).size());
    }
}
