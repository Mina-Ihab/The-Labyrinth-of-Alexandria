package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.LifeLossCause;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CollisionResolver} and {@link Enemy#canEnter(CellType)}.
 * Covers every rule in Section 2.2 and 2.3: wells, loopholes (and non-retriggering),
 * gems (including the 5-life cap), enemy contact, winning on exit, and losing at 0 lives.
 */
class CollisionResolverTest {

    private static final Position ENTRANCE = new Position(1, 1);
    private static final Position WELL_POS = new Position(2, 1);
    private static final Position LOOP_A = new Position(3, 1);
    private static final Position LOOP_B = new Position(5, 5);
    private static final Position EXIT_POS = new Position(6, 6);

    private Maze createTestMaze() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                cells[y][x] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[ENTRANCE.y()][ENTRANCE.x()] = CellType.ENTRANCE;
        cells[WELL_POS.y()][WELL_POS.x()] = CellType.WELL;
        cells[LOOP_A.y()][LOOP_A.x()] = CellType.LOOPHOLE;
        cells[LOOP_B.y()][LOOP_B.x()] = CellType.LOOPHOLE;
        cells[EXIT_POS.y()][EXIT_POS.x()] = CellType.EXIT;

        Map<Position, Position> loopholes = Map.of(
                LOOP_A, LOOP_B,
                LOOP_B, LOOP_A
        );
        return new Maze(size, size, cells, loopholes);
    }

    private GameState newPlayingState() {
        return new GameState(0, 0, GameStatus.PLAYING, Instant.now(), 42L);
    }

    @Test
    void enemyCannotEnterWallWellOrLoophole() {
        assertTrue(Enemy.canEnter(CellType.FLOOR));
        assertTrue(Enemy.canEnter(CellType.ENTRANCE));
        assertTrue(Enemy.canEnter(CellType.EXIT));
        assertFalse(Enemy.canEnter(CellType.WALL));
        assertFalse(Enemy.canEnter(CellType.WELL));
        assertFalse(Enemy.canEnter(CellType.LOOPHOLE));
        assertFalse(Enemy.canEnter(null));
    }

    @Test
    void steppingOnExitWinsGame() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(EXIT_POS);
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        CollisionResult result = resolver.resolveHeroStep(maze, hero, List.of(), new ArrayList<>(), state);

        assertEquals(GameStatus.WON, state.getStatus());
        assertEquals(GameStatus.WON, result.resultingStatus());
        assertNull(result.lifeLossCause());
    }

    @Test
    void steppingOnWellCostsOneLifeAndReturnsHeroToEntrance() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(WELL_POS);
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        CollisionResult result = resolver.resolveHeroStep(maze, hero, List.of(), new ArrayList<>(), state);

        assertEquals(LifeLossCause.WELL, result.lifeLossCause());
        assertEquals(Hero.START_LIVES - 1, hero.getLives());
        assertEquals(ENTRANCE, hero.getPosition());
        assertEquals(GameStatus.PLAYING, state.getStatus());
    }

    @Test
    void losingLastLifeEndsGameAsLost() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(WELL_POS);
        hero.loseLife(); // 3 -> 2
        hero.loseLife(); // 2 -> 1
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        CollisionResult result = resolver.resolveHeroStep(maze, hero, List.of(), new ArrayList<>(), state);

        assertEquals(0, hero.getLives());
        assertEquals(GameStatus.LOST, state.getStatus());
        assertEquals(GameStatus.LOST, result.resultingStatus());
    }

    @Test
    void loopholeTeleportsHeroOncePerMoveAndAllowsAdjacentReentryNextMove() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(LOOP_A);
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        // Stepping onto LOOP_A teleports hero to LOOP_B in one step without bouncing back.
        CollisionResult first = resolver.resolveHeroStep(maze, hero, List.of(), new ArrayList<>(), state);

        assertEquals(LOOP_B, hero.getPosition());
        assertEquals(LOOP_A, first.teleportFrom());
        assertEquals(LOOP_B, first.teleportTo());
        assertEquals(Hero.START_LIVES, hero.getLives());

        // Stepping onto LOOP_B on the subsequent move teleports back to LOOP_A.
        CollisionResult second = resolver.resolveHeroStep(maze, hero, List.of(), new ArrayList<>(), state);

        assertEquals(LOOP_A, hero.getPosition());
        assertEquals(LOOP_B, second.teleportFrom());
        assertEquals(LOOP_A, second.teleportTo());
    }

    @Test
    void gemPickupGrantsLifeCappedAtFiveAndRemovesGem() {
        Maze maze = createTestMaze();
        Position gemPos = new Position(4, 4);
        Hero hero = new Hero(gemPos);
        // Raise hero lives to MAX_LIVES (5) to verify the 5-life cap.
        hero.gainLife(); // 4
        hero.gainLife(); // 5
        List<Gem> gems = new ArrayList<>(List.of(new Gem(gemPos)));
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        CollisionResult result = resolver.resolveHeroStep(maze, hero, List.of(), gems, state);

        assertNotNull(result.collectedGem());
        assertEquals(Hero.MAX_LIVES, hero.getLives());
        assertEquals(1, state.getGemsCollected());
        assertTrue(gems.isEmpty());
    }

    @Test
    void enemyCollisionAfterEnemyMoveCostsLifeAndResetsToEntrance() {
        Maze maze = createTestMaze();
        Position sharedPos = new Position(4, 4);
        Hero hero = new Hero(sharedPos);
        List<Enemy> enemies = List.of(new Enemy(sharedPos));
        GameState state = newPlayingState();
        CollisionResolver resolver = new CollisionResolver();

        CollisionResult result = resolver.resolveEnemyCollisions(maze, hero, enemies, state);

        assertEquals(LifeLossCause.ENEMY, result.lifeLossCause());
        assertEquals(Hero.START_LIVES - 1, hero.getLives());
        assertEquals(ENTRANCE, hero.getPosition());
        assertEquals(GameStatus.PLAYING, state.getStatus());
    }

    @Test
    void enemyWithUnsafeStartingPositionRespawnsAtLeastFiveCellsFromEntrance() {
        Maze maze = createTestMaze();
        Position unsafeStart = new Position(2, 1);
        Hero hero = new Hero(unsafeStart);
        Enemy enemy = new Enemy(unsafeStart);
        List<Enemy> enemies = new ArrayList<>(List.of(enemy));
        GameState state = newPlayingState();

        new CollisionResolver().resolveEnemyCollisions(maze, hero, enemies, state);

        assertTrue(Enemy.isSafeSpawnPosition(enemy.getPosition(), ENTRANCE));
        assertEquals(CellType.FLOOR, maze.cellAt(enemy.getPosition()));
        assertEquals(ENTRANCE, hero.getPosition());
    }
}
