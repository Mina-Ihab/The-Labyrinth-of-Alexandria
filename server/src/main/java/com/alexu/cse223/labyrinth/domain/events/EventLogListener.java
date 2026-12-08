package com.alexu.cse223.labyrinth.domain.events;

import java.util.ArrayList;
import java.util.List;

/**
 * Observer that records human-readable descriptions of domain events emitted
 * during a turn so the API layer can return them to the client.
 * <p>
 * Each call to {@link #drainEvents()} returns the accumulated event messages
 * for the latest turn and clears the internal buffer for the next turn.
 */
public class EventLogListener implements GameEventObserver {

    // Stores formatted event descriptions in the exact order they occurred during a turn.
    private final List<String> pendingEvents = new ArrayList<>();

    /**
     * Formats and appends a received domain event to the pending log buffer.
     *
     * @param event the domain event emitted by {@link GameEventPublisher}; ignored if {@code null}.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event == null) {
            return;
        }

        if (event instanceof HeroMoved moved) {
            pendingEvents.add("HERO_MOVED: (" + moved.newPosition().x() + ", " + moved.newPosition().y() + ")");
        } else if (event instanceof EnemyMoved enemyMoved) {
            pendingEvents.add("ENEMY_MOVED: (" + enemyMoved.newPosition().x() + ", " + enemyMoved.newPosition().y() + ")");
        } else if (event instanceof LifeLost lifeLost) {
            pendingEvents.add("LIFE_LOST: " + lifeLost.lifeLossCause() + " (lives=" + lifeLost.remainingLives() + ")");
        } else if (event instanceof GemCollected gemCollected) {
            pendingEvents.add("GEM_COLLECTED: total=" + gemCollected.totalGemCollected());
        } else if (event instanceof GemSpawned gemSpawned) {
            pendingEvents.add("GEM_SPAWNED: (" + gemSpawned.gem().getPosition().x()
                    + ", " + gemSpawned.gem().getPosition().y() + ")");
        } else if (event instanceof TeleportedThroughLoophole tp) {
            pendingEvents.add("TELEPORTED: (" + tp.fromPosition().x() + ", " + tp.fromPosition().y()
                    + ") -> (" + tp.toPosition().x() + ", " + tp.toPosition().y() + ")");
        } else if (event instanceof GameEnded ended) {
            pendingEvents.add("GAME_ENDED: " + ended.gameStatus());
        }
    }

    /**
     * Returns all events recorded since the last drain and clears the buffer.
     *
     * @return an immutable snapshot of event descriptions for the completed turn.
     */
    public List<String> drainEvents() {
        List<String> snapshot = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return snapshot;
    }
}
