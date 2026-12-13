package com.alexu.cse223.labyrinth.api.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alexu.cse223.labyrinth.api.dto.HudDTO;
import com.alexu.cse223.labyrinth.api.dto.GameSummaryDTO;
import com.alexu.cse223.labyrinth.api.dto.GameStateDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeInfoDTO;
import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.MoveResponseDTO;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.exceptions.NotFoundException;
import com.alexu.cse223.labyrinth.adapter.HudDtoAdapter;
import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.repository.GameRegistry;
import com.alexu.cse223.labyrinth.repository.GameSaveStore;
import com.alexu.cse223.labyrinth.repository.SavedGameSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Service 
public class GameFacade {
    private final GameRegistry registry;
    private final GameSaveStore saveStore;
    private final HudDtoAdapter hudDtoAdapter = new HudDtoAdapter();
    private final ConcurrentHashMap<String, LockHolder> sessionLocks = new ConcurrentHashMap<>();

    private static final class LockHolder {
        final ReentrantLock lock = new ReentrantLock();
        int refs = 0;
    }

    /**
     * Convenience constructor for unit tests without disk persistence.
     *
     * @param registry the game registry.
     */
    public GameFacade(GameRegistry registry) {
        this(registry, GameSaveStore.noop());
    }

    /**
     * Receives the registry and save store as explicit dependencies.
     * Session assembly itself is delegated to GameSessionBuilder.
     */
    @Autowired
    public GameFacade(GameRegistry registry, GameSaveStore saveStore) {
        this.registry = registry;
        this.saveStore = (saveStore != null) ? saveStore : GameSaveStore.noop();
    }

    /**
     * Builds the maze catalog without sending every cell grid. The client can
     * request a maze's full layout separately when needed.
     *
     * @return one summary per registered maze, or an empty list when none exist
     */
    public List<MazeInfoDTO> listMazes() {
        List<MazeInfoDTO> result = new ArrayList<>();

        for (String id : registry.listMazeIds()) {
            Maze maze = registry.getMaze(id);
            result.add(toMazeInfoDTO(id, maze));
        }
        return result;
    }

    /**
     * Creates the detailed response for a maze. The registry ID is supplied
     * separately because a Maze stores its layout, not its catalog ID.
     *
     * @param mazeId ID of the maze to retrieve
     * @return the maze dimensions and cells in row/column order
     */
    public MazeDTO getMaze(String mazeId) {
        Maze maze = registry.getMaze(mazeId);
        return toMazeDTO(mazeId, maze);
    }

    /**
     * Exposes the supported difficulty choices so clients can build their
     * level selector from the server's enum instead of duplicating its values.
     *
     * @return all available game levels
     */
    public List<Level> listLevels() {
        return List.of(Level.values());
    }

    /**
     * Creates a session from the requested maze and options, then asks the
     * registry to store it by game ID. Separate sessions can use the same maze
     * while keeping their game state independent. An unknown maze in this
     * request is treated as invalid input rather than a missing URL resource.
     *
     * @param request player, maze, difficulty, and optional seed for the game
     * @return the initial state to send back to the client
     * @throws IllegalArgumentException if the requested maze is not registered
     */
    public GameStateDTO startGame(StartGameRequest request) {
        Maze maze;
        try {
            maze = registry.getMaze(request.mazeId());
        } catch (NotFoundException exception) {
            throw new IllegalArgumentException("Unknown maze: " + request.mazeId(), exception);
        }

        GameSession session = new GameSessionBuilder()
                .gameId(UUID.randomUUID().toString())
                .playerName(request.playerName())
                .mazeId(request.mazeId())
                .maze(maze)
                .level(request.level())
                .seed(request.seed())
                .fogOfWar(request.fogOfWar())
                .build();

        registry.saveGame(session);
        saveStore.save(session);
        return toGameStateDTO(session, List.of());
    }

    /**
     * Looks up a saved session and returns a snapshot without changing the game.
     *
     * @param gameId ID assigned when the session was created
     * @return the current state of that session
     */
    public GameStateDTO getGame(String gameId) {
        return withGameLock(gameId, () -> {
            GameSession session = registry.getGame(gameId);
            return toGameStateDTO(session, List.of());
        });
    }

    /**
     * Applies one requested move, then returns the updated state and events
     * emitted during that turn. Move and finished-game errors are left for the
     * API error handling layer to translate into HTTP responses.
     *
     * @param gameId ID of the saved game to advance
     * @param request direction selected by the player
     * @return the new game state and HUD for Angular to display after the move
     */
    public MoveResponseDTO moveGame(String gameId, MoveRequest request) {
        return withGameLock(gameId, () -> {
            GameSession session = registry.getGame(gameId);
            session.getTurnEngine().move(request.direction());
            saveStore.save(session);
            List<String> events = session.getEventLogListener().drainEvents();
            return new MoveResponseDTO(
                    toGameStateDTO(session, events),
                    hudDtoAdapter.toHudDto(session)
            );
        });
    }

    /**
     * Builds the HUD view for a saved game using its latest projected state.
     * The adapter also computes the bearing for the HUD response.
     *
     * @param gameId ID of the game whose HUD is requested
     * @return the current HUD values for that game
     */
    public HudDTO getHud(String gameId) {
        return withGameLock(gameId, () -> {
            GameSession session = registry.getGame(gameId);
            return hudDtoAdapter.toHudDto(session);
        });
    }

    /**
     * Rebuilds a game from its original configuration and replaces the saved
     * session, preserving its game ID, player, maze, level, and seed.
     *
     * @param gameId ID of the game to restart
     * @return the reset game state with no turn events
     */
    public GameStateDTO restartGame(String gameId) {
        return withGameLock(gameId, () -> {
            GameSession previousSession = registry.getGame(gameId);
            GameSession restartedSession = new GameSessionBuilder()
                    .gameId(previousSession.getGameId())
                    .playerName(previousSession.getPlayerName())
                    .mazeId(previousSession.getMazeId())
                    .maze(previousSession.getMaze())
                    .level(previousSession.getLevel())
                    .seed(previousSession.getState().getSeed())
                    .fogOfWar(previousSession.getVisibilityMap().isFogOfWarEnabled())
                    .build();

            registry.saveGame(restartedSession);
            saveStore.save(restartedSession);
            return toGameStateDTO(restartedSession, List.of());
        });
    }

    /**
     * Creates a new independent save-slot snapshot of {@code gameId} under a fresh
     * game ID so newer manual saves never overwrite older saves of the same session,
     * character, maze, or level.
     *
     * @param gameId ID of the active game to snapshot.
     * @return the newly created saved-slot {@link GameStateDTO}.
     */
    public GameStateDTO saveGame(String gameId) {
        return withGameLock(gameId, () -> {
            GameSession source = registry.getGame(gameId);
            SavedGameSnapshot base = SavedGameSnapshot.fromSession(source);
            String saveSlotId = UUID.randomUUID().toString();
            SavedGameSnapshot slotSnapshot = new SavedGameSnapshot(
                    saveSlotId,
                    base.playerName(),
                    base.mazeId(),
                    base.level(),
                    base.status(),
                    base.turn(),
                    base.gemsCollected(),
                    base.seed(),
                    base.startedAt(),
                    base.heroPosition(),
                    base.heroLives(),
                    base.enemyPositions(),
                    base.gemPositions()
            );
            GameSession savedSession = GameSessionBuilder.fromSnapshot(slotSnapshot, source.getMaze());
            registry.saveGame(savedSession);
            saveStore.save(savedSession);
            return toGameStateDTO(savedSession, List.of());
        });
    }

    /**
     * Removes a saved game. The registry reports an error if the ID is unknown,
     * allowing the API layer to return a not-found response.
     *
     * @param gameId ID of the game to remove
     */
    public void deleteGame(String gameId) {
        withGameLock(gameId, () -> {
            registry.removeGame(gameId);
            saveStore.delete(gameId);
            return null;
        });
    }

    /**
     * Serializes concurrent operations targeting the same {@code gameId} using
     * reference-counted {@link LockHolder} entries so locks are never removed while
     * another thread is waiting on them and never leak after all callers finish.
     */
    private <T> T withGameLock(String gameId, Supplier<T> action) {
        if (gameId == null || gameId.isBlank()) {
            return action.get();
        }
        LockHolder holder = sessionLocks.compute(gameId, (id, existing) -> {
            LockHolder h = (existing != null) ? existing : new LockHolder();
            h.refs++;
            return h;
        });
        holder.lock.lock();
        try {
            return action.get();
        } finally {
            holder.lock.unlock();
            sessionLocks.computeIfPresent(gameId, (id, existing) -> {
                if (existing == holder && --existing.refs == 0) {
                    return null;
                }
                return existing;
            });
        }
    }

    /**
     * Builds the saved-games list. Summaries keep this response compact; the
     * full board and entity positions are available from the single-game route.
     * A null status means the caller did not request filtering.
     *
     * @param status optional status filter (PLAYING, WON, or LOST), or null
     * @return matching summaries, or an empty list when no games match
     */
    public List<GameSummaryDTO> listGames(GameStatus status) {
        List<GameSummaryDTO> summaries = new ArrayList<>();
        for (GameSession candidate : registry.listGames()) {
            try {
                GameSummaryDTO summary = withGameLock(candidate.getGameId(), () -> {
                    GameSession session = registry.getGame(candidate.getGameId());
                    if (status != null && session.getState().getStatus() != status) {
                        return null;
                    }
                    return new GameSummaryDTO(
                            session.getGameId(),
                            session.getPlayerName(),
                            session.getMazeId(),
                            session.getLevel(),
                            session.getState().getStatus(),
                            session.getState().getTurn(),
                            session.getHero().getLives(),
                            session.getState().getGemsCollected()
                    );
                });
                if (summary != null) {
                    summaries.add(summary);
                }
            } catch (NotFoundException ignored) {
                // Session was deleted concurrently while listing; omit it from the snapshot.
            }
        }
        return summaries;
    }

    /**
     * Projects the registry ID and maze dimensions into the catalog DTO.
     * Keeping this conversion here avoids mixing API response construction
     * into the registry.
     */
    private MazeInfoDTO toMazeInfoDTO(String mazeId, Maze maze) {
        return new MazeInfoDTO(mazeId, maze.getWidth(), maze.getHeight());
    }

    /**
     * Copies the domain maze into the API grid, with each row indexed by y and
     * each column indexed by x. The response also carries the registry ID.
     */
    private MazeDTO toMazeDTO(String mazeId, Maze maze) {
        CellType[][] cells = new CellType[maze.getHeight()][maze.getWidth()];
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                cells[y][x] = maze.cellAt(new Position(x, y));
            }
        }

        return new MazeDTO(mazeId, maze.getWidth(), maze.getHeight(), cells);
    }

    /**
     * Projects the session's current state and the supplied event names into
     * the API response. Start and get-game requests pass an empty event list;
     * move requests pass the events collected for that turn.
     */
    private GameStateDTO toGameStateDTO(GameSession session, List<String> events) {
        int remainingLives = session.getHero().getLives();
        return new GameStateDTO(
                session.getGameId(),
                session.getMazeId(),
                session.getState().getStatus(),
                session.getLevel(),
                remainingLives,
                session.getState().getTurn(),
                session.getState().getGemsCollected(),
                session.getState().getElapsedSeconds(),
                session.getState().calculateScore(remainingLives),
                session.getState().getSeed(),
                session.getHero().getPosition(),
                session.getEnemies().stream().map(enemy -> enemy.getPosition()).toList(),
                session.getActiveGems().stream().map(gem -> gem.getPosition()).toList(),
                events,
                session.getVisibilityMap().isFogOfWarEnabled(),
                session.getVisibilityMap().discoveredCells(session.getState().getTurn())
        );
    }
}
