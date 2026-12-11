package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Thread-safe GoF Singleton holding the shared in-memory catalog of {@link Maze}
 * templates and active {@link GameSession} instances.
 * <p>
 * Implemented using the Initialization-on-Demand Holder idiom so that:
 * <ul>
 *     <li>Only one instance exists at the Java class level (even outside Spring in unit tests).</li>
 *     <li>Lazy, thread-safe initialization is guaranteed by the JVM class-loading specification.</li>
 *     <li>Spring can still inject it into {@code GameFacade} via a {@code @Bean} factory method
 *         returning {@link #getInstance()}.</li>
 * </ul>
 */
public final class GameRegistry {

    // ConcurrentHashMaps guarantee thread-safe reads and writes across concurrent HTTP requests.
    private final Map<String, Maze> mazes = new ConcurrentHashMap<>();
    private final Map<String, GameSession> games = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> gameLocks = new ConcurrentHashMap<>();

    /**
     * Private constructor prevents direct instantiation from outside this class.
     */
    private GameRegistry() {
    }

    /**
     * Initialization-on-demand holder class loaded only on the first call to {@link #getInstance()}.
     */
    private static final class Holder {
        private static final GameRegistry INSTANCE = new GameRegistry();
    }

    /**
     * Returns the single authoritative {@link GameRegistry} instance.
     *
     * @return the global singleton {@link GameRegistry}.
     */
    public static GameRegistry getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * Registers (or replaces) a maze template in the catalog under the given ID.
     *
     * @param mazeId non-blank unique identifier for the maze.
     * @param maze   the validated {@link Maze} instance to store.
     * @throws IllegalArgumentException if {@code mazeId} is null/blank or {@code maze} is null.
     */
    public void registerMaze(String mazeId, Maze maze) {
        if (mazeId == null || mazeId.isBlank()) {
            throw new IllegalArgumentException("Maze ID must not be null or blank.");
        }
        if (maze == null) {
            throw new IllegalArgumentException("Maze must not be null.");
        }
        mazes.put(mazeId, maze);
    }

    /**
     * Retrieves a registered maze by its catalog ID.
     *
     * @param mazeId the maze identifier to look up.
     * @return the stored {@link Maze}.
     * @throws NotFoundException if no maze is registered under {@code mazeId}.
     */
    public Maze getMaze(String mazeId) {
        if (mazeId == null || mazeId.isBlank()) {
            throw new NotFoundException("Unknown maze ID: " + mazeId);
        }
        Maze maze = mazes.get(mazeId);
        if (maze == null) {
            throw new NotFoundException("Maze not found: " + mazeId);
        }
        return maze;
    }

    /**
     * Returns an unmodifiable, deterministically sorted snapshot of all registered maze IDs.
     *
     * @return sorted set of available maze IDs.
     */
    public Set<String> listMazeIds() {
        return Collections.unmodifiableSet(new TreeSet<>(mazes.keySet()));
    }

    /**
     * Saves or replaces an active {@link GameSession} keyed by its {@code gameId}.
     *
     * @param session the session to store.
     * @throws IllegalArgumentException if {@code session} or its {@code gameId} is null/blank.
     */
    public void saveGame(GameSession session) {
        if (session == null || session.getGameId() == null || session.getGameId().isBlank()) {
            throw new IllegalArgumentException("GameSession and its gameId must not be null or blank.");
        }
        games.put(session.getGameId(), session);
    }

    /**
     * Retrieves a saved game session by its ID.
     *
     * @param gameId the session identifier to look up.
     * @return the matching {@link GameSession}.
     * @throws NotFoundException if no session exists for {@code gameId}.
     */
    public GameSession getGame(String gameId) {
        if (gameId == null || gameId.isBlank()) {
            throw new NotFoundException("Unknown game ID: " + gameId);
        }
        GameSession session = games.get(gameId);
        if (session == null) {
            throw new NotFoundException("Game not found: " + gameId);
        }
        return session;
    }

    /**
     * Returns an immutable snapshot of all currently stored game sessions.
     *
     * @return collection of active and finished {@link GameSession} instances.
     */
    public Collection<GameSession> listGames() {
        return List.copyOf(games.values());
    }

    /**
     * Executes {@code action} while holding a per-game lock for {@code gameId},
     * preventing concurrent requests for the same session from mutating it simultaneously
     * without blocking operations on other game sessions.
     *
     * @param gameId the target game session identifier.
     * @param action the operation to run under the per-game lock.
     * @param <T>    return type of {@code action}.
     * @return the value returned by {@code action}.
     */
    public <T> T withGameLock(String gameId, Supplier<T> action) {
        if (gameId == null || gameId.isBlank()) {
            return action.get();
        }
        ReentrantLock lock = gameLocks.computeIfAbsent(gameId, id -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes a game session from the registry.
     *
     * @param gameId ID of the session to delete.
     * @throws NotFoundException if no session exists for {@code gameId}.
     */
    public void removeGame(String gameId) {
        if (gameId == null || gameId.isBlank() || games.remove(gameId) == null) {
            throw new NotFoundException("Game not found: " + gameId);
        }
        gameLocks.remove(gameId);
    }

    /**
     * Clears all stored game sessions and their per-game locks. Intended for test isolation.
     */
    public void clearGames() {
        games.clear();
        gameLocks.clear();
    }

    /**
     * Clears all registered maze templates. Intended for test isolation.
     */
    public void clearMazes() {
        mazes.clear();
    }

    /**
     * Clears all mutable state (games, locks, and mazes) from the singleton registry.
     */
    public void clearAll() {
        clearGames();
        clearMazes();
    }
}
