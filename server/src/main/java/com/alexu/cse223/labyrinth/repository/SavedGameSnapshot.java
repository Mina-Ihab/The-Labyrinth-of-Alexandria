package com.alexu.cse223.labyrinth.repository;

import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

import java.time.Instant;
import java.util.List;

/**
 * Serializable snapshot of a {@link GameSession} persisted to disk so saved games
 * survive server restarts and can be resumed from the client.
 */
public record SavedGameSnapshot(
        String gameId,
        String playerName,
        String mazeId,
        Level level,
        GameStatus status,
        int turn,
        int gemsCollected,
        long seed,
        Instant startedAt,
        Position heroPosition,
        int heroLives,
        List<Position> enemyPositions,
        List<Position> gemPositions
) {
    /**
     * Captures a {@link SavedGameSnapshot} from a live {@link GameSession}.
     *
     * @param session the active or finished session to snapshot.
     * @return an immutable {@link SavedGameSnapshot}.
     */
    public static SavedGameSnapshot fromSession(GameSession session) {
        return new SavedGameSnapshot(
                session.getGameId(),
                session.getPlayerName(),
                session.getMazeId(),
                session.getLevel(),
                session.getState().getStatus(),
                session.getState().getTurn(),
                session.getState().getGemsCollected(),
                session.getState().getSeed(),
                session.getState().getStartedAt(),
                session.getHero().getPosition(),
                session.getHero().getLives(),
                session.getEnemies().stream().map(Enemy::getPosition).toList(),
                session.getActiveGems().stream().map(Gem::getPosition).toList()
        );
    }
}
