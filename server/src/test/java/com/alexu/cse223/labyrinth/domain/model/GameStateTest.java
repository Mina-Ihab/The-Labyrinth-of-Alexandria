package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class GameStateTest {

    // Checks that construction preserves the initial game values.
    @Test
    void storesInitialValues() {
        Instant startedAt = Instant.parse("2026-01-01T00:00:00Z");
        GameState state = new GameState(2, 3, GameStatus.PLAYING, startedAt, 42L);

        assertEquals(2, state.getTurn());
        assertEquals(3, state.getGemsCollected());
        assertEquals(GameStatus.PLAYING, state.getStatus());
        assertEquals(startedAt, state.getStartedAt());
        assertEquals(42L, state.getSeed());
    }

    // Checks that mutable game values can be updated after construction.
    @Test
    void updatesTurnGemsAndStatus() {
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 42L);

        state.setTurn(4);
        state.setGemsCollected(2);
        state.setStatus(GameStatus.WON);

        assertEquals(4, state.getTurn());
        assertEquals(2, state.getGemsCollected());
        assertEquals(GameStatus.WON, state.getStatus());
    }

    // Checks that a negative starting turn is rejected.
    @Test
    void rejectsNegativeStartingTurn() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameState(-1, 0, GameStatus.PLAYING, Instant.now(), 1L));
    }

    // Checks that a negative initial gem count is rejected.
    @Test
    void rejectsNegativeGemCount() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameState(0, -1, GameStatus.PLAYING, Instant.now(), 1L));
    }

    // Checks that a null game status is rejected.
    @Test
    void rejectsNullStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameState(0, 0, null, Instant.now(), 1L));
    }

    // Checks that a null start time is rejected.
    @Test
    void rejectsNullStartTime() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameState(0, 0, GameStatus.PLAYING, null, 1L));
    }

    // Checks that setTurn, setGemsCollected, and setStatus reject invalid values.
    @Test
    void settersRejectInvalidValues() {
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 1L);

        assertThrows(IllegalArgumentException.class, () -> state.setTurn(-1));
        assertThrows(IllegalArgumentException.class, () -> state.setGemsCollected(-1));
        assertThrows(IllegalArgumentException.class, () -> state.setStatus(null));
    }
}
