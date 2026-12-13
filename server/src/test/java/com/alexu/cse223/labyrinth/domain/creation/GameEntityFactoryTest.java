package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.engine.RandomSource;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.strategy.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.strategy.GreedyChaseStrategy;
import com.alexu.cse223.labyrinth.domain.strategy.RandomWalkStrategy;
import com.alexu.cse223.labyrinth.domain.strategy.ShortestPathChaseStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GameEntityFactory}, verifying hero, enemy, gem, and
 * movement strategy creation across difficulty levels.
 * Uses JUnit 5 and Mockito mocks for {@link Maze} and {@link RandomSource}.
 */
@ExtendWith(MockitoExtension.class)
class GameEntityFactoryTest {

    @Mock
    private Maze maze;

    @Mock
    private RandomSource random;

    // Configures an 8x8 walled mock maze whose interior cells are FLOOR except heroStart (ENTRANCE).
    private void stubSimpleFloorMaze(Position heroStart) {
        lenient().when(maze.getWidth()).thenReturn(8);
        lenient().when(maze.getHeight()).thenReturn(8);
        lenient().when(maze.entrance()).thenReturn(heroStart);
        lenient().when(maze.cellAt(any(Position.class))).thenAnswer(invocation -> {
            Position p = invocation.getArgument(0);
            if (p.equals(heroStart)) {
                return CellType.ENTRANCE;
            }
            if (p.x() == 0 || p.y() == 0 || p.x() == 7 || p.y() == 7) {
                return CellType.WALL;
            }
            return CellType.FLOOR;
        });
    }

    // Verifies that forLevel() returns a factory for every valid Level and rejects null.
    @Test
    void forLevelReturnsFactoryForEveryDifficultyAndRejectsNull() {
        assertNotNull(GameEntityFactory.forLevel(Level.EASY));
        assertNotNull(GameEntityFactory.forLevel(Level.MEDIUM));
        assertNotNull(GameEntityFactory.forLevel(Level.HARD));
        assertThrows(IllegalArgumentException.class, () -> GameEntityFactory.forLevel(null));
    }

    // Verifies that createHero() spawns the hero at the maze entrance with full starting lives.
    @Test
    void createHeroPlacesHeroAtMazeEntranceWithStartingLives() {
        Position entrance = new Position(1, 1);
        when(maze.entrance()).thenReturn(entrance);

        GameEntityFactory factory = GameEntityFactory.forLevel(Level.EASY);
        Hero hero = factory.createHero(maze);

        assertEquals(entrance, hero.getPosition());
        assertEquals(Hero.START_LIVES, hero.getLives());
        verify(maze).entrance();
    }

    // Verifies that createGem() constructs a Gem at the given board position.
    @Test
    void createGemPlacesGemAtRequestedPosition() {
        Position gemPos = new Position(3, 4);
        GameEntityFactory factory = GameEntityFactory.forLevel(Level.MEDIUM);

        Gem gem = factory.createGem(gemPos);

        assertNotNull(gem);
        assertEquals(gemPos, gem.getPosition());
    }

    // Verifies that each difficulty factory creates its matching EnemyMovementStrategy.
    @Test
    void createEnemyStrategyReturnsDistinctStrategiesPerLevel() {
        EnemyMovementStrategy easy = GameEntityFactory.forLevel(Level.EASY).createEnemyStrategy();
        EnemyMovementStrategy medium = GameEntityFactory.forLevel(Level.MEDIUM).createEnemyStrategy();
        EnemyMovementStrategy hard = GameEntityFactory.forLevel(Level.HARD).createEnemyStrategy();

        assertInstanceOf(RandomWalkStrategy.class, easy);
        assertInstanceOf(GreedyChaseStrategy.class, medium);
        assertInstanceOf(ShortestPathChaseStrategy.class, hard);
    }

    // Verifies that enemies spawn on distinct FLOOR cells away from the hero and scale with difficulty.
    @Test
    void createEnemiesSpawnsOnValidUniqueFloorCellsAwayFromHero() {
        Position heroStart = new Position(1, 1);
        stubSimpleFloorMaze(heroStart);
        when(random.nextInt(anyInt())).thenReturn(0);

        List<Enemy> easyEnemies = GameEntityFactory.forLevel(Level.EASY).createEnemies(maze, heroStart, random);
        List<Enemy> mediumEnemies = GameEntityFactory.forLevel(Level.MEDIUM).createEnemies(maze, heroStart, random);
        List<Enemy> hardEnemies = GameEntityFactory.forLevel(Level.HARD).createEnemies(maze, heroStart, random);

        assertFalse(easyEnemies.isEmpty());
        assertTrue(mediumEnemies.size() >= easyEnemies.size());
        assertTrue(hardEnemies.size() >= mediumEnemies.size());

        Set<Position> uniquePositions = new HashSet<>();
        for (Enemy enemy : hardEnemies) {
            Position pos = enemy.getPosition();
            assertNotEquals(heroStart, pos);
            assertTrue(Enemy.isSafeSpawnPosition(pos, heroStart));
            assertEquals(CellType.FLOOR, maze.cellAt(pos));
            assertTrue(uniquePositions.add(pos), "Enemies should not spawn on the same cell");
        }

        verify(random, atLeastOnce()).nextInt(anyInt());
    }

    @Test
    void createEnemiesDoesNotSpawnInsideFiveCellsOfEntrance() {
        Position entrance = new Position(1, 1);
        when(maze.getWidth()).thenReturn(4);
        when(maze.getHeight()).thenReturn(4);

        List<Enemy> enemies = GameEntityFactory.forLevel(Level.EASY)
                .createEnemies(maze, entrance, random);

        assertTrue(enemies.isEmpty());
        verifyNoInteractions(random);
    }

}
