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

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract Factory / Factory Method for creating game entities and difficulty-specific
 * enemy movement strategies.
 * <p>
 * Centralizing entity instantiation here ensures that adding a new enemy variant,
 * gem type, or difficulty level only requires updating this creation hierarchy rather
 * than hunting down {@code new Enemy()} or {@code new Gem()} calls across the engine.
 */
public abstract class GameEntityFactory {

    private static final int EASY_ENEMY_COUNT = 2;
    private static final int MEDIUM_ENEMY_COUNT = 3;
    private static final int HARD_ENEMY_COUNT = 4;
    private static final int MEDIUM_SENSING_RADIUS = 5;

    /**
     * Protected constructor for subclasses representing each difficulty tier.
     */
    protected GameEntityFactory() {
    }

    /**
     * Factory Method returning the concrete {@link GameEntityFactory} for the given difficulty level.
     *
     * @param level the chosen difficulty level.
     * @return a factory configured for {@code level}.
     * @throws IllegalArgumentException if {@code level} is {@code null}.
     */
    public static GameEntityFactory forLevel(Level level) {
        if (level == null) {
            throw new IllegalArgumentException("Difficulty level must not be null.");
        }
        return switch (level) {
            case EASY -> new EasyEntityFactory();
            case MEDIUM -> new MediumEntityFactory();
            case HARD -> new HardEntityFactory();
        };
    }

    /**
     * Creates the hero at the maze's entrance with starting lives.
     *
     * @param maze the maze the hero is entering.
     * @return a newly initialized {@link Hero}.
     * @throws IllegalArgumentException if {@code maze} is {@code null}.
     */
    public Hero createHero(Maze maze) {
        if (maze == null) {
            throw new IllegalArgumentException("Maze must not be null.");
        }
        return new Hero(maze.entrance());
    }

    /**
     * Creates a gem at the specified board position.
     *
     * @param position the grid cell where the gem is placed.
     * @return a new {@link Gem} at {@code position}.
     * @throws IllegalArgumentException if {@code position} is {@code null}.
     */
    public Gem createGem(Position position) {
        return new Gem(position);
    }

    /**
     * Creates the {@link EnemyMovementStrategy} corresponding to this factory's difficulty level.
     *
     * @return the difficulty-appropriate movement strategy.
     */
    public abstract EnemyMovementStrategy createEnemyStrategy();

    /**
     * Returns the default number of enemies spawned for this difficulty level.
     *
     * @return the default enemy count (at least 2 per specification).
     */
    public abstract int defaultEnemyCount();

    /**
     * Spawns the default number of enemies for this factory's difficulty level on distinct
     * {@link CellType#FLOOR} cells at least five Manhattan steps from the hero's starting position.
     *
     * @param maze      the maze to populate.
     * @param heroStart the hero's initial position (excluded from enemy spawns).
     * @param random    the seeded random source used to pick spawn cells deterministically.
     * @return an unmodifiable or mutable list of newly created {@link Enemy} instances.
     * @throws IllegalArgumentException if any argument is {@code null}.
     */
    public List<Enemy> createEnemies(Maze maze, Position heroStart, RandomSource random) {
        return createEnemies(maze, heroStart, random, defaultEnemyCount());
    }

    /**
     * Spawns {@code count} enemies on distinct {@link CellType#FLOOR} cells at least five
     * Manhattan steps from {@code heroStart}, using deterministic row-major candidate scanning
     * and {@code random}.
     *
     * @param maze      the maze to populate.
     * @param heroStart the hero's initial position (excluded from enemy spawns).
     * @param random    the seeded random source used to pick spawn cells deterministically.
     * @param count     requested number of enemies to spawn (must be non-negative).
     * @return a list of newly created {@link Enemy} instances (capped by available floor cells).
     * @throws IllegalArgumentException if {@code maze}, {@code heroStart}, or {@code random} is {@code null},
     *                                  or if {@code count} is negative.
     */
    public List<Enemy> createEnemies(Maze maze, Position heroStart, RandomSource random, int count) {
        if (maze == null || heroStart == null || random == null) {
            throw new IllegalArgumentException("Maze, heroStart, and random must not be null.");
        }
        if (count < 0) {
            throw new IllegalArgumentException("Enemy count must not be negative.");
        }

        // Collect all valid FLOOR cells in deterministic row-major order (y, then x)
        // so that a fixed seed always produces the exact same enemy placements.
        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                Position pos = new Position(x, y);
                if (Enemy.isSafeSpawnPosition(pos, heroStart) && maze.cellAt(pos) == CellType.FLOOR) {
                    candidates.add(pos);
                }
            }
        }

        int targetCount = Math.min(count, candidates.size());
        List<Enemy> enemies = new ArrayList<>(targetCount);
        for (int i = 0; i < targetCount; i++) {
            int chosenIndex = random.nextInt(candidates.size());
            Position spawnPos = candidates.remove(chosenIndex);
            enemies.add(new Enemy(spawnPos));
        }
        return enemies;
    }

    /**
     * Concrete factory for {@link Level#EASY}: 2 enemies with {@link RandomWalkStrategy}.
     */
    private static final class EasyEntityFactory extends GameEntityFactory {
        @Override
        public EnemyMovementStrategy createEnemyStrategy() {
            return new RandomWalkStrategy();
        }

        @Override
        public int defaultEnemyCount() {
            return EASY_ENEMY_COUNT;
        }
    }

    /**
     * Concrete factory for {@link Level#MEDIUM}: 3 enemies with {@link GreedyChaseStrategy}.
     */
    private static final class MediumEntityFactory extends GameEntityFactory {
        @Override
        public EnemyMovementStrategy createEnemyStrategy() {
            return new GreedyChaseStrategy(MEDIUM_SENSING_RADIUS);
        }

        @Override
        public int defaultEnemyCount() {
            return MEDIUM_ENEMY_COUNT;
        }
    }

    /**
     * Concrete factory for {@link Level#HARD}: 4 enemies with {@link ShortestPathChaseStrategy}.
     */
    private static final class HardEntityFactory extends GameEntityFactory {
        @Override
        public EnemyMovementStrategy createEnemyStrategy() {
            return new ShortestPathChaseStrategy();
        }

        @Override
        public int defaultEnemyCount() {
            return HARD_ENEMY_COUNT;
        }
    }
}
