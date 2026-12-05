package com.alexu.cse223.labyrinth;

import com.alexu.cse223.labyrinth.domain.engine.TurnEngine;
import com.alexu.cse223.labyrinth.domain.model.*;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.alexu.cse223.labyrinth.domain.model.enums.CellType.*;
import static org.junit.jupiter.api.Assertions.*;

class TurnEngineTest {

    private static final Position ENTRANCE_POS = new Position(1, 1);

    private GameState newState() {
        return new GameState(0, 0, GameStatus.RUNNING, 0L, 42L);
    }

    /** Builds a 1-corridor maze (row y=1) with walls above and below. */
    private Maze corridor(Map<Position, Position> loopholes, CellType... row) {
        int w = row.length;
        CellType[][] cells = new CellType[3][w];
        for (int x = 0; x < w; x++) {
            cells[0][x] = WALL;
            cells[1][x] = row[x];
            cells[2][x] = WALL;
        }
        return new Maze(w, 3, cells, loopholes);
    }

    private TurnEngine engine(GameState state, Hero hero, Maze maze) {
        return new TurnEngine(state, maze, hero);
    }

    private Hero heroAtEntrance() {
        return new Hero(ENTRANCE_POS);
    }

    // ---------- legal / illegal moves ----------

    @Test
    void validMoveAdvancesTurnAndMovesHero() {
        GameState state = newState();
        Hero hero = heroAtEntrance();
        engine(state, hero, corridor(Map.of(), WALL, ENTRANCE, FLOOR, FLOOR, WALL)).move(Direction.RIGHT);
        assertEquals(1, state.getTurn());
        assertEquals(new Position(2, 1), hero.getPosition());
    }

    @Test
    void moveIntoWallThrowsAndTurnDoesNotAdvance() {
        GameState state = newState();
        TurnEngine e = engine(state, heroAtEntrance(), corridor(Map.of(), WALL, ENTRANCE, FLOOR, WALL));
        assertThrows(IllegalMoveException.class, () -> e.move(Direction.UP));
        assertEquals(0, state.getTurn());
    }

    @Test
    void moveOffGridThrowsAndHeroStaysPut() {
        GameState state = newState();
        Hero hero = new Hero(new Position(0, 1));
        TurnEngine e = engine(state, hero, corridor(Map.of(), ENTRANCE, FLOOR, FLOOR));
        assertThrows(IllegalMoveException.class, () -> e.move(Direction.LEFT));
        assertEquals(new Position(0, 1), hero.getPosition());
        assertEquals(0, state.getTurn());
    }

    // ---------- well ----------

    @Test
    void wellCostsLifeAndReturnsHeroToEntrance() {
        GameState state = newState();
        Hero hero = heroAtEntrance();
        engine(state, hero, corridor(Map.of(), WALL, ENTRANCE, WELL, EXIT, WALL)).move(Direction.RIGHT);
        assertEquals(2, hero.getLives());
        assertEquals(ENTRANCE_POS, hero.getPosition());
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    // ---------- loophole ----------

    @Test
    void loopholeTeleportsToPartnerWithoutLosingLife() {
        GameState state = newState();
        Hero hero = heroAtEntrance();
        Position a = new Position(2, 1), b = new Position(5, 1);
        Maze maze = corridor(Map.of(a, b, b, a), WALL, ENTRANCE, LOOPHOLE, FLOOR, FLOOR, LOOPHOLE, FLOOR, WALL);
        engine(state, hero, maze).move(Direction.RIGHT);
        assertEquals(b, hero.getPosition());
        assertEquals(3, hero.getLives());
    }

    @Test
    void loopholeDoesNotRetriggerOnArrival() {
        GameState state = newState();
        Hero hero = heroAtEntrance();
        Position a = new Position(2, 1), b = new Position(5, 1);
        Maze maze = corridor(Map.of(a, b, b, a), WALL, ENTRANCE, LOOPHOLE, FLOOR, FLOOR, LOOPHOLE, FLOOR, WALL);
        engine(state, hero, maze).move(Direction.RIGHT);
        // hero is on b; if it retriggered he would be back on a
        assertEquals(b, hero.getPosition());
        assertNotEquals(a, hero.getPosition());
    }

    // ---------- win / lose ----------

    @Test
    void steppingOnExitWinsTheGame() {
        GameState state = newState();
        engine(state, heroAtEntrance(), corridor(Map.of(), WALL, ENTRANCE, EXIT, WALL)).move(Direction.RIGHT);
        assertEquals(GameStatus.WON, state.getStatus());
    }

    @Test
    void losingLastLifeEndsGameAsLost() {
        GameState state = newState();
        Hero hero = heroAtEntrance();
        hero.setLives(1);
        engine(state, hero, corridor(Map.of(), WALL, ENTRANCE, WELL, EXIT, WALL)).move(Direction.RIGHT);
        assertEquals(0, hero.getLives());
        assertEquals(GameStatus.LOST, state.getStatus());
    }

    // ---------- finished game ----------

    @Test
    void moveAfterWonThrows() {
        GameState state = newState();
        state.setStatus(GameStatus.WON);
        TurnEngine e = engine(state, heroAtEntrance(), corridor(Map.of(), WALL, ENTRANCE, FLOOR, WALL));
        assertThrows(GameFinishedException.class, () -> e.move(Direction.RIGHT));
    }

    @Test
    void moveAfterLostThrows() {
        GameState state = newState();
        state.setStatus(GameStatus.LOST);
        TurnEngine e = engine(state, heroAtEntrance(), corridor(Map.of(), WALL, ENTRANCE, FLOOR, WALL));
        assertThrows(GameFinishedException.class, () -> e.move(Direction.RIGHT));
    }

    @Test
    void finishedGameDoesNotAdvanceTurn() {
        GameState state = newState();
        state.setStatus(GameStatus.WON);
        TurnEngine e = engine(state, heroAtEntrance(), corridor(Map.of(), WALL, ENTRANCE, FLOOR, WALL));
        assertThrows(GameFinishedException.class, () -> e.move(Direction.RIGHT));
        assertEquals(0, state.getTurn());
    }
}