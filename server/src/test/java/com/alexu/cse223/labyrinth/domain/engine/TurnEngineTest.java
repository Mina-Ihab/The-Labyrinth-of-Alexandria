package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TurnEngine} verifying turn progression, illegal moves,
 * and rejection of moves on finished games.
 */
class TurnEngineTest {

    private TurnEngine engineWithHeroAt(int x, int y, GameState state) {
        // Maze requires at least 8x8 dimensions per Maze constructor validation.
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                boolean border = (r == 0 || c == 0 || r == size - 1 || c == size - 1);
                cells[r][c] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[6][6] = CellType.EXIT;

        Maze maze = new Maze(size, size, cells, Map.of());
        Hero hero = new Hero(new Position(x, y));
        List<Enemy> enemies = new ArrayList<>();
        List<Gem> activeGems = new ArrayList<>();
        CollisionResolver resolver = new CollisionResolver();
        GemSpawner spawner = new GemSpawner(new Random(state.getSeed()), 0.0, 3);

        return new TurnEngine(state, maze, hero, enemies, activeGems, resolver, spawner);
    }

    @Test
    void moveAfterGameFinishedThrows() {
        GameState state = new GameState(0, 0, GameStatus.WON, Instant.now(), 42L);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        assertThrows(GameFinishedException.class, () -> engine.move(Direction.RIGHT));
    }

    @Test
    void moveIntoWallThrowsAndTurnDoesNotAdvance() {
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 42L);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        assertThrows(IllegalMoveException.class, () -> engine.move(Direction.UP));
        assertEquals(0, state.getTurn());
    }

    @Test
    void validMoveAdvancesTurn() {
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 42L);
        TurnEngine engine = engineWithHeroAt(1, 1, state);
        engine.move(Direction.RIGHT);
        assertEquals(1, state.getTurn());
    }

    @Test
    void lifeLossUpdatesHudProjectorPositionBackToEntrance() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                boolean border = (r == 0 || c == 0 || r == size - 1 || c == size - 1);
                cells[r][c] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][2] = CellType.WELL;
        cells[6][6] = CellType.EXIT;

        Maze maze = new Maze(size, size, cells, Map.of());
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 42L);
        Hero hero = new Hero(new Position(1, 1));
        com.alexu.cse223.labyrinth.domain.events.GameEventPublisher publisher =
                new com.alexu.cse223.labyrinth.domain.events.GameEventPublisher();
        com.alexu.cse223.labyrinth.domain.events.HudProjector hud =
                new com.alexu.cse223.labyrinth.domain.events.HudProjector(
                        hero.getPosition(), hero.getLives(), 0, GameStatus.PLAYING, null);
        publisher.subscribe(hud);

        TurnEngine engine = new TurnEngine(
                state, maze, hero, new ArrayList<>(), new ArrayList<>(),
                new CollisionResolver(), new GemSpawner(new Random(42L), 0.0, 3),
                null, publisher, new Random(42L));

        engine.move(Direction.RIGHT); // Steps into WELL at (2,1), returns to ENTRANCE (1,1)

        assertEquals(new Position(1, 1), hero.getPosition());
        assertEquals(new Position(1, 1), hud.getHeroPosition());
        assertEquals(2, hud.getRemainingLives());
    }

    @Test
    void heroCannotLoseTwoLivesInOneTurn() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                boolean border = (r == 0 || c == 0 || r == size - 1 || c == size - 1);
                cells[r][c] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][2] = CellType.WELL;
        cells[6][6] = CellType.EXIT;

        Maze maze = new Maze(size, size, cells, Map.of());
        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 11L);
        Hero hero = new Hero(new Position(1, 1));
        // Enemy is already standing on ENTRANCE (1,1) when hero steps into WELL (2,1).
        List<Enemy> enemies = new ArrayList<>(List.of(new Enemy(new Position(1, 1))));
        TurnEngine engine = new TurnEngine(
                state, maze, hero, enemies, new ArrayList<>(),
                new CollisionResolver(), new GemSpawner(new Random(11L), 0.0, 3));

        engine.move(Direction.RIGHT);

        assertEquals(2, hero.getLives(), "Hero should lose at most 1 life per turn");
        assertEquals(new Position(1, 1), hero.getPosition());
    }
}
