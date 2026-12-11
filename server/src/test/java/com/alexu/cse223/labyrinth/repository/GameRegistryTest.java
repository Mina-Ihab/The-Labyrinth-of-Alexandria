package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the Singleton {@link GameRegistry}, covering maze catalog
 * registration/lookup and active game session management.
 * Uses JUnit 5 and Mockito mocks for {@link Maze} and {@link GameSession}.
 */
@ExtendWith(MockitoExtension.class)
class GameRegistryTest {

    private GameRegistry registry;

    @Mock
    private Maze maze;

    @Mock
    private GameSession session1;

    @Mock
    private GameSession session2;

    // Reset all singleton state before each test so neither games nor mazes leak across tests.
    @BeforeEach
    void setUp() {
        registry = GameRegistry.getInstance();
        registry.clearAll();
    }

    // Clean up all singleton state after each test to leave the Singleton empty.
    @AfterEach
    void tearDown() {
        registry.clearAll();
    }

    // Verifies that getInstance() always returns the exact same Singleton instance.
    @Test
    void getInstanceAlwaysReturnsSameSingleton() {
        GameRegistry first = GameRegistry.getInstance();
        GameRegistry second = GameRegistry.getInstance();

        assertNotNull(first);
        assertSame(first, second);
    }

    // Verifies that a registered maze can be retrieved by its ID.
    @Test
    void registerMazeAndGetMazeReturnsStoredMockMaze() {
        registry.registerMaze("maze-test", maze);

        Maze retrieved = registry.getMaze("maze-test");
        assertSame(maze, retrieved);
    }

    // Verifies that listMazeIds() includes mazes added via registerMaze().
    @Test
    void listMazeIdsIncludesRegisteredMaze() {
        registry.registerMaze("maze-listed", maze);

        Set<String> ids = registry.listMazeIds();
        assertTrue(ids.contains("maze-listed"));
    }

    // Verifies that null/blank maze IDs and null Maze instances are rejected.
    @Test
    void registerMazeRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> registry.registerMaze(null, maze));
        assertThrows(IllegalArgumentException.class, () -> registry.registerMaze("   ", maze));
        assertThrows(IllegalArgumentException.class, () -> registry.registerMaze("maze-1", null));
    }

    // Verifies that looking up an unregistered maze ID throws NotFoundException.
    @Test
    void getMazeThrowsNotFoundForUnknownId() {
        assertThrows(NotFoundException.class, () -> registry.getMaze("unknown-maze-id"));
    }

    // Verifies that a saved game session can be retrieved by its game ID.
    @Test
    void saveGameAndGetGameReturnsStoredSession() {
        when(session1.getGameId()).thenReturn("game-1");

        registry.saveGame(session1);
        GameSession loaded = registry.getGame("game-1");

        assertSame(session1, loaded);
        verify(session1, atLeastOnce()).getGameId();
    }

    // Verifies that looking up a missing game ID throws NotFoundException.
    @Test
    void getGameThrowsNotFoundForUnknownId() {
        assertThrows(NotFoundException.class, () -> registry.getGame("missing-game"));
    }

    // Verifies that listGames() returns every currently saved game session.
    @Test
    void listGamesReturnsAllSavedSessions() {
        when(session1.getGameId()).thenReturn("g-1");
        when(session2.getGameId()).thenReturn("g-2");

        registry.saveGame(session1);
        registry.saveGame(session2);

        Collection<GameSession> games = registry.listGames();
        assertEquals(2, games.size());
        assertTrue(games.contains(session1));
        assertTrue(games.contains(session2));
    }

    // Verifies that removeGame() deletes an existing game and throws NotFoundException if absent.
    @Test
    void removeGameDeletesExistingAndThrowsWhenMissing() {
        when(session1.getGameId()).thenReturn("g-remove");
        registry.saveGame(session1);

        registry.removeGame("g-remove");

        assertThrows(NotFoundException.class, () -> registry.getGame("g-remove"));
        assertThrows(NotFoundException.class, () -> registry.removeGame("g-remove"));
    }

    // Verifies that clearGames() empties all saved game sessions from the registry.
    @Test
    void clearGamesRemovesAllActiveSessions() {
        when(session1.getGameId()).thenReturn("g-clear");
        registry.saveGame(session1);

        registry.clearGames();

        assertTrue(registry.listGames().isEmpty());
        assertThrows(NotFoundException.class, () -> registry.getGame("g-clear"));
    }

    @Test
    void listMazeIdsReturnsDeterministicallySortedIds() {
        registry.registerMaze("maze-3", maze);
        registry.registerMaze("maze-1", maze);
        registry.registerMaze("maze-2", maze);

        var ids = registry.listMazeIds().stream().filter(id -> id.startsWith("maze-")).toList();
        assertTrue(ids.indexOf("maze-1") < ids.indexOf("maze-2"));
        assertTrue(ids.indexOf("maze-2") < ids.indexOf("maze-3"));
    }
}
