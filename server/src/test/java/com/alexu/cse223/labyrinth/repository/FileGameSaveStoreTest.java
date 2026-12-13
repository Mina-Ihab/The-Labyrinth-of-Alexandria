package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.api.service.GameFacade;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link FileGameSaveStore} verifying that saved sessions
 * persist to disk, reload into a fresh registry, and can be deleted cleanly.
 */
class FileGameSaveStoreTest {

    @TempDir
    Path tempDir;

    private GameRegistry registry;

    @BeforeEach
    void setUp() {
        registry = GameRegistry.getInstance();
        registry.clearAll();
        registry.registerMaze("maze-save", createOpenMaze());
    }

    @AfterEach
    void tearDown() {
        registry.clearAll();
    }

    private Maze createOpenMaze() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                cells[y][x] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[6][6] = CellType.EXIT;
        return new Maze(size, size, cells, Map.of());
    }

    @Test
    void saveLoadAndDeletePersistAcrossRegistryClear() {
        FileGameSaveStore store = new FileGameSaveStore(tempDir);
        GameFacade facade = new GameFacade(registry, store);

        var created = facade.startGame(new StartGameRequest("Justin", "maze-save", Level.EASY, 42L));
        var afterMove = facade.moveGame(created.gameId(), new MoveRequest(Direction.RIGHT));

        // Simulate server restart: clear in-memory games, then reload from disk.
        registry.clearGames();
        assertTrue(registry.listGames().isEmpty());

        store.loadAll(registry);
        var loaded = facade.getGame(created.gameId());

        assertEquals(afterMove.gameState().turn(), loaded.turn());
        assertEquals(afterMove.gameState().hero(), loaded.hero());
        assertEquals(afterMove.gameState().lives(), loaded.lives());

        facade.deleteGame(created.gameId());
        registry.clearGames();
        store.loadAll(registry);
        assertThrows(NotFoundException.class, () -> facade.getGame(created.gameId()));
    }

    @Test
    void manualSaveCreatesNewSlotWithoutOverwritingOlderSaves() {
        FileGameSaveStore store = new FileGameSaveStore(tempDir);
        GameFacade facade = new GameFacade(registry, store);

        var active = facade.startGame(new StartGameRequest("Justin", "maze-save", Level.EASY, 42L));
        var save1 = facade.saveGame(active.gameId());

        facade.moveGame(active.gameId(), new MoveRequest(Direction.RIGHT));
        var save2 = facade.saveGame(active.gameId());

        assertNotEquals(save1.gameId(), save2.gameId());
        assertEquals(0, facade.getGame(save1.gameId()).turn());
        assertEquals(1, facade.getGame(save2.gameId()).turn());
    }
}
