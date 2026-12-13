package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.domain.creation.GameSession;

/**
 * Persistence port for saving, deleting, and reloading {@link GameSession} snapshots.
 */
public interface GameSaveStore {

    /**
     * Persists the latest state of {@code session}.
     *
     * @param session the game session to save.
     */
    void save(GameSession session);

    /**
     * Deletes any persisted state associated with {@code gameId}.
     *
     * @param gameId the session identifier to delete.
     */
    void delete(String gameId);

    /**
     * Reloads all persisted sessions into {@code registry} on startup.
     *
     * @param registry target registry to populate.
     */
    void loadAll(GameRegistry registry);

    /**
     * Returns a no-op {@link GameSaveStore} for isolated unit tests.
     *
     * @return a store that performs no I/O.
     */
    static GameSaveStore noop() {
        return new GameSaveStore() {
            @Override
            public void save(GameSession session) {
            }

            @Override
            public void delete(String gameId) {
            }

            @Override
            public void loadAll(GameRegistry registry) {
            }
        };
    }
}
