package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * File-backed {@link GameSaveStore} persisting each {@link GameSession} as JSON
 * under a configurable directory so saved games survive server restarts.
 */
public class FileGameSaveStore implements GameSaveStore {

    private static final Logger logger = LoggerFactory.getLogger(FileGameSaveStore.class);

    private final Path saveDirectory;
    private final ObjectMapper objectMapper;

    /**
     * Creates a file-backed store rooted at {@code saveDirectory}.
     *
     * @param saveDirectory directory where {@code <gameId>.json} files are stored.
     */
    public FileGameSaveStore(Path saveDirectory) {
        this.saveDirectory = saveDirectory;
        this.objectMapper = JsonMapper.builder().findAndAddModules().build();
    }

    @Override
    public void save(GameSession session) {
        if (session == null || session.getGameId() == null || session.getGameId().isBlank()) {
            return;
        }
        try {
            Files.createDirectories(saveDirectory);
            Path target = resolveSaveFile(session.getGameId());
            SavedGameSnapshot snapshot = SavedGameSnapshot.fromSession(session);
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(target.toFile(), snapshot);
        } catch (Exception e) {
            logger.warn("Failed to persist game session {}", session.getGameId(), e);
        }
    }

    @Override
    public void delete(String gameId) {
        if (gameId == null || gameId.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveSaveFile(gameId));
        } catch (IOException e) {
            logger.warn("Failed to delete saved game file for {}", gameId, e);
        }
    }

    @Override
    public void loadAll(GameRegistry registry) {
        if (!Files.isDirectory(saveDirectory)) {
            return;
        }
        try (Stream<Path> files = Files.list(saveDirectory)) {
            files.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .forEach(path -> loadSingleFile(path, registry));
        } catch (IOException e) {
            logger.warn("Failed to scan saved games directory {}", saveDirectory, e);
        }
    }

    private void loadSingleFile(Path file, GameRegistry registry) {
        try {
            SavedGameSnapshot snapshot = objectMapper.readValue(file.toFile(), SavedGameSnapshot.class);
            Maze maze = registry.getMaze(snapshot.mazeId());
            GameSession restored = GameSessionBuilder.fromSnapshot(snapshot, maze);
            registry.saveGame(restored);
        } catch (Exception e) {
            logger.warn("Skipping invalid saved game file {}", file.getFileName(), e);
        }
    }

    private Path resolveSaveFile(String gameId) {
        // Sanitize gameId so path traversal characters cannot escape saveDirectory.
        String safeId = gameId.replaceAll("[^a-zA-Z0-9_-]", "_");
        return saveDirectory.resolve(safeId + ".json");
    }
}
