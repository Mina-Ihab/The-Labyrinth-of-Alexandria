package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.LifeLossCause;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the behavior of the HudProjector.
 */
class HudProjectorTest {

    private HudProjector hudProjector;

    /**
     * Initializes the HudProjector before each test.
     */
    @BeforeEach
    void setUp() {
        hudProjector = new HudProjector(
                new Position(1, 1),
                3,
                0,
                GameStatus.PLAYING,
                null
        );
    }

    /**
     * Tests that the hero position is updated after a HeroMoved event.
     */
    @Test
    void heroMovedEventUpdatesHeroPosition() {
        Position newPosition = new Position(2, 1);

        // Publish a hero movement event to the projector.
        hudProjector.onEvent(new HeroMoved(
                new Position(1, 1),
                newPosition
        ));

        assertEquals(newPosition, hudProjector.getHeroPosition());
    }

    /**
     * Tests that a LifeLost event updates the remaining lives and loss cause.
     */
    @Test
    void lifeLostEventUpdatesLivesAndCause() {
        hudProjector.onEvent(new LifeLost(LifeLossCause.WELL, 2));

        assertEquals(2, hudProjector.getRemainingLives());
        assertEquals(LifeLossCause.WELL, hudProjector.getLifeLossCause());
    }

    /**
     * Tests that a GemCollected event updates the total collected gems.
     */
    @Test
    void gemCollectedEventUpdatesTotalGemsAndLivesCappedAtMax() {
        hudProjector.onEvent(new GemCollected(1));
        assertEquals(1, hudProjector.getTotalGemsCollected());
        assertEquals(4, hudProjector.getRemainingLives());

        hudProjector.onEvent(new GemCollected(2));
        assertEquals(5, hudProjector.getRemainingLives());

        hudProjector.onEvent(new GemCollected(3));
        assertEquals(5, hudProjector.getRemainingLives());
    }

    /**
     * Tests that a GameEnded event updates the game status.
     */
    @Test
    void gameEndedEventUpdatesGameStatus() {
        hudProjector.onEvent(new GameEnded(GameStatus.WON));

        assertEquals(GameStatus.WON, hudProjector.getGameStatus());
    }

    /**
     * Tests that a TeleportedThroughLoophole event updates the hero position.
     */
    @Test
    void teleportedEventUpdatesHeroPosition() {
        Position destination = new Position(5, 5);

        hudProjector.onEvent(new TeleportedThroughLoophole(
                new Position(2, 1),
                destination
        ));

        assertEquals(destination, hudProjector.getHeroPosition());
    }

    /**
     * Tests that the projector keeps its current values when an unrelated
     * event is received.
     */
    @Test
    void unrelatedEventDoesNotChangeHudData() {
        Position originalPosition = hudProjector.getHeroPosition();

        // EnemyMoved is not part of the data currently projected by the HUD.
        hudProjector.onEvent(new EnemyMoved(
                new Position(3, 3),
                new Position(4, 3)
        ));

        assertEquals(originalPosition, hudProjector.getHeroPosition());
        assertEquals(3, hudProjector.getRemainingLives());
        assertEquals(0, hudProjector.getTotalGemsCollected());
        assertEquals(GameStatus.PLAYING, hudProjector.getGameStatus());
        assertNull(hudProjector.getLifeLossCause());
    }
}
