package com.alexu.cse223.labyrinth.api.service;

import com.alexu.cse223.labyrinth.api.dto.GameStateDTO;
import com.alexu.cse223.labyrinth.api.dto.GameSummaryDTO;
import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import com.alexu.cse223.labyrinth.repository.GameRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Concurrency regression tests for {@link GameFacade} verifying per-game locking
 * under simultaneous moves, restarts, deletions, and game listing.
 */
class GameFacadeConcurrencyTest {

    private GameRegistry registry;
    private GameFacade facade;

    @BeforeEach
    void setUp() {
        registry = GameRegistry.getInstance();
        registry.clearAll();
        registry.registerMaze("open-maze", createOpenMaze());
        facade = new GameFacade(registry);
    }

    @AfterEach
    void tearDown() {
        registry.clearAll();
    }

    private Maze createOpenMaze() {
        int size = 12;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                cells[y][x] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[10][10] = CellType.EXIT;
        return new Maze(size, size, cells, Map.of());
    }

    @Test
    void simultaneousMovesOnSameGameAreSerializedWithoutLostTurns() throws Exception {
        GameStateDTO created = facade.startGame(
                new StartGameRequest("Justin", "open-maze", Level.EASY, 42L));
        String gameId = created.gameId();

        int threads = 8;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Direction dir = (i % 2 == 0) ? Direction.RIGHT : Direction.LEFT;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(5, TimeUnit.SECONDS));
                    try {
                        return facade.moveGame(gameId, new MoveRequest(dir)).gameState().turn();
                    } catch (IllegalMoveException | GameFinishedException e) {
                        return -1;
                    }
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int succeeded = 0;
            for (Future<Integer> future : futures) {
                if (future.get(5, TimeUnit.SECONDS) > 0) {
                    succeeded++;
                }
            }
            GameStateDTO finalState = facade.getGame(gameId);
            assertEquals(succeeded, finalState.turn());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentMoveAndRestartCompleteWithoutExceptionsOrCorruptState() throws Exception {
        GameStateDTO created = facade.startGame(
                new StartGameRequest("Justin", "open-maze", Level.EASY, 42L));
        String gameId = created.gameId();

        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Callable<Void>> tasks = List.of(
                    () -> { start.await(5, TimeUnit.SECONDS); facade.moveGame(gameId, new MoveRequest(Direction.RIGHT)); return null; },
                    () -> { start.await(5, TimeUnit.SECONDS); facade.restartGame(gameId); return null; },
                    () -> { start.await(5, TimeUnit.SECONDS); facade.moveGame(gameId, new MoveRequest(Direction.DOWN)); return null; },
                    () -> { start.await(5, TimeUnit.SECONDS); facade.getHud(gameId); return null; }
            );
            List<Future<Void>> futures = new ArrayList<>();
            for (Callable<Void> task : tasks) {
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<Void> f : futures) {
                f.get(5, TimeUnit.SECONDS);
            }
            GameStateDTO after = facade.getGame(gameId);
            assertNotNull(after);
            assertEquals(gameId, after.gameId());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentMoveAndDeleteResolveCleanlyWithEitherMoveSuccessOrNotFound() throws Exception {
        GameStateDTO created = facade.startGame(
                new StartGameRequest("Justin", "open-maze", Level.EASY, 42L));
        String gameId = created.gameId();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Boolean> moveFuture = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                try {
                    facade.moveGame(gameId, new MoveRequest(Direction.RIGHT));
                    return true;
                } catch (NotFoundException expected) {
                    return false;
                }
            });
            Future<Void> deleteFuture = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                facade.deleteGame(gameId);
                return null;
            });

            start.countDown();
            deleteFuture.get(5, TimeUnit.SECONDS);
            assertNotNull(moveFuture.get(5, TimeUnit.SECONDS));
            assertThrows(NotFoundException.class, () -> facade.getGame(gameId));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void listGamesRemainsSafeWhileSessionsAreUpdatedAndDeletedConcurrently() throws Exception {
        List<String> gameIds = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            gameIds.add(facade.startGame(
                    new StartGameRequest("P" + i, "open-maze", Level.EASY, 100L + i)).gameId());
        }

        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> updater = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                for (int i = 0; i < 3; i++) {
                    facade.moveGame(gameIds.get(i), new MoveRequest(Direction.RIGHT));
                }
                return null;
            });
            Future<?> deleter = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                for (int i = 3; i < 6; i++) {
                    facade.deleteGame(gameIds.get(i));
                }
                return null;
            });
            Future<List<GameSummaryDTO>> lister = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return facade.listGames(null);
            });

            start.countDown();
            updater.get(5, TimeUnit.SECONDS);
            deleter.get(5, TimeUnit.SECONDS);
            List<GameSummaryDTO> listed = lister.get(5, TimeUnit.SECONDS);
            assertNotNull(listed);
            assertEquals(3, facade.listGames(null).size());
        } finally {
            pool.shutdownNow();
        }
    }
}
