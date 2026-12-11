package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * Spawns collectible {@link Gem}s on unoccupied {@link CellType#FLOOR} cells at the end of a turn.
 * <p>
 * All randomness is driven by an injected {@link Random} instance (never {@code Math.random()})
 * so that games created with a fixed seed replay identically.
 */
public class GemSpawner {

    /** Default per-turn probability of spawning a gem when below the board cap (Section 2.2). */
    public static final double DEFAULT_SPAWN_PROBABILITY = 0.15;

    /** Default maximum number of active gems allowed on the board simultaneously (Section 2.2). */
    public static final int DEFAULT_MAX_GEMS = 3;

    // Injected PRNG so unit tests can supply a seeded Random for deterministic behavior.
    private final Random random;

    // Probability in [0.0, 1.0] that a gem spawns on a given turn.
    private final double spawnProbability;

    // Upper bound on active gems present on the board at once.
    private final int maxGems;

    // Factory used to instantiate spawned Gem entities (routed through GameEntityFactory).
    private final Function<Position, Gem> gemFactory;

    /**
     * Creates a {@code GemSpawner} using the default spawn probability ({@value #DEFAULT_SPAWN_PROBABILITY})
     * and default maximum gem cap ({@value #DEFAULT_MAX_GEMS}).
     *
     * @param random the seeded random generator used for spawn rolls and cell selection.
     * @throws IllegalArgumentException if {@code random} is null.
     */
    public GemSpawner(Random random) {
        this(random, DEFAULT_SPAWN_PROBABILITY, DEFAULT_MAX_GEMS);
    }

    /**
     * Creates a {@code GemSpawner} with custom spawn probability and board cap.
     *
     * @param random           the seeded random generator used for spawn rolls and cell selection.
     * @param spawnProbability probability in {@code [0.0, 1.0]} of spawning a gem on a turn.
     * @param maxGems          maximum number of active gems allowed on the board ({@code >= 0}).
     * @throws IllegalArgumentException if {@code random} is null, {@code spawnProbability} is outside
     *                                  {@code [0.0, 1.0]}, or {@code maxGems} is negative.
     */
    public GemSpawner(Random random, double spawnProbability, int maxGems) {
        this(random, spawnProbability, maxGems, Gem::new);
    }

    /**
     * Creates a {@code GemSpawner} with custom spawn probability, board cap, and gem factory.
     *
     * @param random           the seeded random generator used for spawn rolls and cell selection.
     * @param spawnProbability probability in {@code [0.0, 1.0]} of spawning a gem on a turn.
     * @param maxGems          maximum number of active gems allowed on the board ({@code >= 0}).
     * @param gemFactory       factory function used to instantiate spawned {@link Gem} objects.
     * @throws IllegalArgumentException if {@code random} or {@code gemFactory} is null,
     *                                  {@code spawnProbability} is outside {@code [0.0, 1.0]},
     *                                  or {@code maxGems} is negative.
     */
    public GemSpawner(Random random, double spawnProbability, int maxGems, Function<Position, Gem> gemFactory) {
        if (random == null) {
            throw new IllegalArgumentException("Random instance must not be null.");
        }
        if (gemFactory == null) {
            throw new IllegalArgumentException("Gem factory must not be null.");
        }
        if (Double.isNaN(spawnProbability) || spawnProbability < 0.0 || spawnProbability > 1.0) {
            throw new IllegalArgumentException("Spawn probability must be between 0.0 and 1.0.");
        }
        if (maxGems < 0) {
            throw new IllegalArgumentException("Max gems must be greater than or equal to 0.");
        }

        this.random = random;
        this.spawnProbability = spawnProbability;
        this.maxGems = maxGems;
        this.gemFactory = gemFactory;
    }

    /**
     * Attempts to spawn a single gem on a free {@link CellType#FLOOR} cell.
     * <p>
     * A spawn occurs only if:
     * <ol>
     *     <li>{@code activeGems.size() < maxGems}</li>
     *     <li>{@code random.nextDouble() < spawnProbability}</li>
     *     <li>At least one {@code FLOOR} cell is unoccupied by the hero, any enemy, or any existing gem.</li>
     * </ol>
     * When a gem is spawned, it is added directly to {@code activeGems} and returned.
     *
     * @param maze       the maze grid to inspect for {@code FLOOR} cells.
     * @param hero       the hero whose current position must not be spawned on.
     * @param enemies    the active enemies whose positions must not be spawned on.
     * @param activeGems the mutable list of gems currently on the board; updated if a gem spawns.
     * @return an {@link Optional} containing the newly spawned {@link Gem}, or empty if no gem spawned.
     * @throws IllegalArgumentException if any argument is null.
     */
    public Optional<Gem> trySpawn(Maze maze, Hero hero, List<Enemy> enemies, List<Gem> activeGems) {
        if (maze == null || hero == null || enemies == null || activeGems == null) {
            throw new IllegalArgumentException("Maze, hero, enemies, and activeGems must not be null.");
        }

        // Step 1: Respect the board cap (G). Never exceed maxGems active gems.
        if (activeGems.size() >= maxGems) {
            return Optional.empty();
        }

        // Step 2: Roll against the configured spawn probability (p).
        // Using nextDouble() < p ensures p = 0.0 never spawns and p = 1.0 always attempts to spawn.
        if (random.nextDouble() >= spawnProbability) {
            return Optional.empty();
        }

        // Step 3: Build a fast lookup set of all currently occupied positions
        // so we do not spawn a gem on top of the hero, an enemy, or another gem.
        Set<Position> occupied = new HashSet<>();
        occupied.add(hero.getPosition());
        for (Enemy enemy : enemies) {
            occupied.add(enemy.getPosition());
        }
        for (Gem gem : activeGems) {
            occupied.add(gem.getPosition());
        }

        // Step 4: Scan the maze grid in deterministic row-major order (y then x)
        // so that seeded Random.nextInt(freeCells.size()) always picks the exact same cell.
        List<Position> freeFloorCells = new ArrayList<>();
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                Position candidate = new Position(x, y);
                if (maze.cellAt(candidate) == CellType.FLOOR && !occupied.contains(candidate)) {
                    freeFloorCells.add(candidate);
                }
            }
        }

        // Step 5: If the board has no free FLOOR cells left, skip spawning gracefully.
        if (freeFloorCells.isEmpty()) {
            return Optional.empty();
        }

        // Step 6: Choose one free cell uniformly at random, create the Gem via the factory, and record it.
        Position chosen = freeFloorCells.get(random.nextInt(freeFloorCells.size()));
        Gem spawned = gemFactory.apply(chosen);
        activeGems.add(spawned);
        return Optional.of(spawned);
    }

    /**
     * @return the configured per-turn spawn probability in {@code [0.0, 1.0]}.
     */
    public double getSpawnProbability() {
        return spawnProbability;
    }

    /**
     * @return the configured maximum number of simultaneous gems on the board.
     */
    public int getMaxGems() {
        return maxGems;
    }
}
