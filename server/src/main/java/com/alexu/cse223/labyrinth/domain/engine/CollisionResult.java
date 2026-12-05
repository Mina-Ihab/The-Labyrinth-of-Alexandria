package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.LifeLossCause;

/**
 * Immutable summary of what occurred during a collision or cell-effect check.
 * <p>
 * This decouples {@link CollisionResolver} from the event bus ({@code GameEvent}) so that
 * {@code TurnEngine} can inspect this result and publish the corresponding domain events.
 *
 * @param lifeLossCause    the cause if the hero lost a life during this check, or {@code null}.
 * @param collectedGem     the {@link Gem} picked up during this check, or {@code null}.
 * @param teleportFrom     the loophole entry {@link Position} if teleported, or {@code null}.
 * @param teleportTo       the loophole destination {@link Position} if teleported, or {@code null}.
 * @param resultingStatus  the {@link GameStatus} after resolving effects/collisions.
 */
public record CollisionResult(
        LifeLossCause lifeLossCause,
        Gem collectedGem,
        Position teleportFrom,
        Position teleportTo,
        GameStatus resultingStatus
) {
    /**
     * Convenience factory for a step where no special collision or status change occurred.
     *
     * @param status the current {@link GameStatus}.
     * @return an empty {@link CollisionResult} carrying the current status.
     */
    public static CollisionResult none(GameStatus status) {
        return new CollisionResult(null, null, null, null, status);
    }
}
