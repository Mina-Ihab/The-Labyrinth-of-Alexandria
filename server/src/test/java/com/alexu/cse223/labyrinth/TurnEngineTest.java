package com.alexu.cse223.labyrinth;

import com.alexu.cse223.labyrinth.domain.engine.TurnEngine;
import com.alexu.cse223.labyrinth.domain.model.*;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnEngineTest {

    private TurnEngine engineWithHeroAt(int x, int y, GameState state) {
        CellType[][] cells = {
            { CellType.WALL, CellType.WALL,  CellType.WALL },
            { CellType.WALL, CellType.FLOOR, CellType.FLOOR },
            { CellType.WALL, CellType.WALL,  CellType.WALL }
        };
        // we should use something like mock loopholePairs here
        return new TurnEngine(state, new Maze(3, 3, cells, loopholePairs), new Hero(new Position(x, y)));
    }

    @Test
    void moveAfterGameFinishedThrows() {
        // we should use something like mock here for the attributes
        GameState state = new GameState(startingTurn, gemsCollected, status, startedAt, seed);
        state.setStatus(GameStatus.WON);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        assertThrows(GameFinishedException.class, () -> engine.move(Direction.RIGHT));
    }

    @Test
    void moveIntoWallThrowsAndTurnDoesNotAdvance() {
        // we should use something like mock here for the attributes
        GameState state = new GameState(startingTurn, gemsCollected, status, startedAt, seed);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        assertThrows(IllegalMoveException.class, () -> engine.move(Direction.UP));
        assertEquals(0, state.getTurn());
    }

    @Test
    void validMoveAdvancesTurn() {
        // we should use something like mock here for the attributes
        GameState state = new GameState(startingTurn, gemsCollected, status, startedAt, seed);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        engine.move(Direction.RIGHT);
        assertEquals(1, state.getTurn());
    }
}

