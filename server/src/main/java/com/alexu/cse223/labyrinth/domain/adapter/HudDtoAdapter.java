package com.alexu.cse223.labyrinth.domain.adapter;

import com.alexu.cse223.labyrinth.api.dto.HudDTO;
import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.events.HudProjector;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;

/**
 * Adapter pattern translating internal event-projected domain state ({@link HudProjector})
 * and maze exit geometry into the REST API's {@link HudDTO} contract.
 * <p>
 * Isolates the domain's {@link HudProjector} from API DTO changes and encapsulates
 * the compass bearing calculation towards the nearest exit.
 */
public class HudDtoAdapter {

    /**
     * Adapts the given {@link GameSession}'s event-driven {@link HudProjector} snapshot
     * into a {@link HudDTO} for the REST response.
     *
     * @param session the active or finished game session.
     * @return a {@link HudDTO} containing lives, position, turn, bearing, gems, and level.
     * @throws IllegalArgumentException if {@code session} is {@code null}.
     */
    public HudDTO toHudDto(GameSession session) {
        if (session == null) {
            throw new IllegalArgumentException("GameSession must not be null.");
        }

        HudProjector projector = session.getHudProjector();
        Position heroPos = projector.getHeroPosition();
        double bearing = computeBearingToNearestExit(heroPos, session.getMaze().exits());

        return new HudDTO(
                projector.getRemainingLives(),
                heroPos,
                session.getState().getTurn(),
                bearing,
                projector.getTotalGemsCollected(),
                session.getLevel()
        );
    }

    /**
     * Computes the clockwise compass bearing in degrees {@code [0.0, 360.0)} from
     * {@code heroPos} to the nearest exit cell (measured by Euclidean distance), where
     * {@code 0.0°} points North (up, {@code -y}), {@code 90.0°} East (right, {@code +x}),
     * {@code 180.0°} South (down, {@code +y}), and {@code 270.0°} West (left, {@code -x}).
     *
     * @param heroPos the hero's current position.
     * @param exits   list of exit positions in the maze.
     * @return compass bearing in degrees {@code [0.0, 360.0)}.
     */
    public double computeBearingToNearestExit(Position heroPos, List<Position> exits) {
        if (heroPos == null || exits == null || exits.isEmpty()) {
            return 0.0;
        }

        Position nearest = exits.get(0);
        double bestDistSq = distanceSquared(heroPos, nearest);
        for (int i = 1; i < exits.size(); i++) {
            Position candidate = exits.get(i);
            double distSq = distanceSquared(heroPos, candidate);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = candidate;
            }
        }

        int dx = nearest.x() - heroPos.x();
        int dy = nearest.y() - heroPos.y();
        if (dx == 0 && dy == 0) {
            return 0.0;
        }

        // Grid y increases downward, so North corresponds to -dy.
        double degrees = Math.toDegrees(Math.atan2(dx, -dy));
        return (degrees + 360.0) % 360.0;
    }

    private double distanceSquared(Position a, Position b) {
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        return dx * dx + dy * dy;
    }
}
