package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.engine.CollisionResolver;
import com.alexu.cse223.labyrinth.domain.engine.GemSpawner;
import com.alexu.cse223.labyrinth.domain.engine.RandomSource;
import com.alexu.cse223.labyrinth.domain.engine.SeededRandomSource;
import com.alexu.cse223.labyrinth.domain.engine.TurnEngine;
import com.alexu.cse223.labyrinth.domain.events.EventLogListener;
import com.alexu.cse223.labyrinth.domain.events.GameEventPublisher;
import com.alexu.cse223.labyrinth.domain.events.HudProjector;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.VisibilityMap;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.strategy.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.repository.SavedGameSnapshot;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Builder pattern for assembling a fully wired {@link GameSession}.
 * <p>
 * Separates optional configuration parameters ({@code seed}, {@code gemRate},
 * {@code maxGems}, {@code enemyCount}) from construction logic so new optional
 * settings can be added without telescoping constructors or breaking callers.
 */
public class GameSessionBuilder {

    // JavaScript Number.MAX_SAFE_INTEGER (2^53 - 1) so auto-generated seeds round-trip
    // through JSON and the Angular client without losing precision.
    private static final long MAX_JS_SAFE_SEED = 9_007_199_254_740_991L;

    // Generator used only to pick a default seed when the caller omits an explicit seed.
    private static final Random DEFAULT_SEED_GENERATOR = new Random();

    private String gameId;
    private String playerName;
    private String mazeId;
    private Maze maze;
    private Level level;
    private Long seed;
    private double gemRate = GemSpawner.DEFAULT_SPAWN_PROBABILITY;
    private int maxGems = GemSpawner.DEFAULT_MAX_GEMS;
    private Integer enemyCount;
    private boolean fogOfWar;

    /**
     * Sets the unique identifier for the session.
     *
     * @param gameId non-blank game session ID.
     * @return this builder for chaining.
     */
    public GameSessionBuilder gameId(String gameId) {
        this.gameId = gameId;
        return this;
    }

    /**
     * Sets the player's display name.
     *
     * @param playerName non-blank player name.
     * @return this builder for chaining.
     */
    public GameSessionBuilder playerName(String playerName) {
        this.playerName = playerName;
        return this;
    }

    /**
     * Sets the catalog identifier of the maze.
     *
     * @param mazeId non-blank maze ID.
     * @return this builder for chaining.
     */
    public GameSessionBuilder mazeId(String mazeId) {
        this.mazeId = mazeId;
        return this;
    }

    /**
     * Sets the {@link Maze} layout for the session.
     *
     * @param maze the validated maze instance.
     * @return this builder for chaining.
     */
    public GameSessionBuilder maze(Maze maze) {
        this.maze = maze;
        return this;
    }

    /**
     * Sets the difficulty {@link Level}, which determines enemy count and movement strategy.
     *
     * @param level the difficulty level.
     * @return this builder for chaining.
     */
    public GameSessionBuilder level(Level level) {
        this.level = level;
        return this;
    }

    /**
     * Sets an optional random seed for deterministic replay. If {@code null}, a seed
     * is generated automatically when {@link #build()} is called.
     *
     * @param seed optional seed value, or {@code null}.
     * @return this builder for chaining.
     */
    public GameSessionBuilder seed(Long seed) {
        this.seed = seed;
        return this;
    }

    /**
     * Sets the per-turn gem spawn probability.
     *
     * @param gemRate probability in {@code [0.0, 1.0]}.
     * @return this builder for chaining.
     */
    public GameSessionBuilder gemRate(double gemRate) {
        this.gemRate = gemRate;
        return this;
    }

    /**
     * Sets the maximum number of gems simultaneously active on the board.
     *
     * @param maxGems non-negative gem cap.
     * @return this builder for chaining.
     */
    public GameSessionBuilder maxGems(int maxGems) {
        this.maxGems = maxGems;
        return this;
    }

    /**
     * Overrides the default enemy count provided by {@link GameEntityFactory}.
     *
     * @param enemyCount explicit non-negative enemy count, or {@code null} to use level default.
     * @return this builder for chaining.
     */
    public GameSessionBuilder enemyCount(Integer enemyCount) {
        this.enemyCount = enemyCount;
        return this;
    }

    /**
     * Selects whether the session starts with fog of war enabled.
     *
     * @param fogOfWar {@code true} to hide undiscovered cells
     * @return this builder for chaining
     */
    public GameSessionBuilder fogOfWar(boolean fogOfWar) {
        this.fogOfWar = fogOfWar;
        return this;
    }

    /**
     * Validates configuration, instantiates domain entities via {@link GameEntityFactory},
     * subscribes observers to {@link GameEventPublisher}, and returns the wired {@link GameSession}.
     *
     * @return a ready-to-play {@link GameSession}.
     * @throws IllegalArgumentException if any required field is missing/invalid.
     */
    public GameSession build() {
        validateRequiredFields();

        long resolvedSeed = (seed != null)
                ? seed
                : DEFAULT_SEED_GENERATOR.nextLong(1L, MAX_JS_SAFE_SEED + 1L);
        // Use a single shared Random stream for initial enemy spawning, gem spawning, and enemy AI.
        Random sessionRandom = new Random(resolvedSeed);
        RandomSource spawnRandom = new SeededRandomSource(sessionRandom);

        GameEntityFactory factory = GameEntityFactory.forLevel(level);
        Hero hero = factory.createHero(maze);

        int resolvedEnemyCount = (enemyCount != null) ? enemyCount : factory.defaultEnemyCount();
        List<Enemy> enemies = factory.createEnemies(maze, hero.getPosition(), spawnRandom, resolvedEnemyCount);
        EnemyMovementStrategy strategy = factory.createEnemyStrategy();

        GameState state = new GameState(0, 0, GameStatus.PLAYING, Instant.now(), resolvedSeed);
        VisibilityMap visibilityMap = new VisibilityMap(maze.getWidth(), maze.getHeight(), fogOfWar);
        visibilityMap.update(hero.getPosition(), state.getTurn());
        List<Gem> activeGems = new ArrayList<>();

        CollisionResolver resolver = new CollisionResolver();
        GemSpawner spawner = new GemSpawner(sessionRandom, gemRate, maxGems, factory::createGem);

        // Wire the Observer pattern: HudProjector and EventLogListener react to TurnEngine events.
        GameEventPublisher publisher = new GameEventPublisher();
        HudProjector hudProjector = new HudProjector(
                hero.getPosition(),
                hero.getLives(),
                state.getGemsCollected(),
                state.getStatus(),
                null
        );
        EventLogListener eventLogListener = new EventLogListener();
        publisher.subscribe(hudProjector);
        publisher.subscribe(eventLogListener);

        TurnEngine turnEngine = new TurnEngine(
                state,
                maze,
                hero,
                enemies,
                activeGems,
                resolver,
                spawner,
                strategy,
                publisher,
                sessionRandom,
                visibilityMap
        );

        return new GameSession(
                gameId,
                playerName,
                mazeId,
                maze,
                level,
                state,
                hero,
                enemies,
                activeGems,
                turnEngine,
                hudProjector,
                eventLogListener,
                visibilityMap
        );
    }

    /**
     * Reconstructs a {@link GameSession} from a persisted {@link SavedGameSnapshot}
     * and its corresponding {@link Maze}.
     *
     * @param snapshot persisted snapshot of the saved session.
     * @param maze     the validated maze layout matching {@code snapshot.mazeId()}.
     * @return a fully wired {@link GameSession} ready to resume play.
     * @throws IllegalArgumentException if {@code snapshot} or {@code maze} is {@code null}.
     */
    public static GameSession fromSnapshot(SavedGameSnapshot snapshot, Maze maze) {
        if (snapshot == null || maze == null) {
            throw new IllegalArgumentException("Snapshot and maze must not be null.");
        }

        GameEntityFactory factory = GameEntityFactory.forLevel(snapshot.level());
        EnemyMovementStrategy strategy = factory.createEnemyStrategy();
        Random sessionRandom = new Random(snapshot.seed());

        Hero hero = new Hero(snapshot.heroPosition());
        // Adjust hero lives from START_LIVES (3) to the persisted heroLives count.
        while (hero.getLives() > snapshot.heroLives()) {
            hero.loseLife();
        }
        while (hero.getLives() < snapshot.heroLives()) {
            hero.gainLife();
        }

        List<Enemy> enemies = new ArrayList<>();
        if (snapshot.enemyPositions() != null) {
            for (Position pos : snapshot.enemyPositions()) {
                enemies.add(new Enemy(pos));
            }
        }

        List<Gem> activeGems = new ArrayList<>();
        if (snapshot.gemPositions() != null) {
            for (Position pos : snapshot.gemPositions()) {
                activeGems.add(factory.createGem(pos));
            }
        }

        GameState state = new GameState(
                snapshot.turn(),
                snapshot.gemsCollected(),
                snapshot.status(),
                snapshot.startedAt(),
                snapshot.seed()
        );
        VisibilityMap visibilityMap = new VisibilityMap(maze.getWidth(), maze.getHeight(), false);
        visibilityMap.update(hero.getPosition(), state.getTurn());

        CollisionResolver resolver = new CollisionResolver();
        GemSpawner spawner = new GemSpawner(
                sessionRandom,
                GemSpawner.DEFAULT_SPAWN_PROBABILITY,
                GemSpawner.DEFAULT_MAX_GEMS,
                factory::createGem
        );

        GameEventPublisher publisher = new GameEventPublisher();
        HudProjector hudProjector = new HudProjector(
                hero.getPosition(),
                hero.getLives(),
                state.getGemsCollected(),
                state.getStatus(),
                null
        );
        EventLogListener eventLogListener = new EventLogListener();
        publisher.subscribe(hudProjector);
        publisher.subscribe(eventLogListener);

        TurnEngine turnEngine = new TurnEngine(
                state,
                maze,
                hero,
                enemies,
                activeGems,
                resolver,
                spawner,
                strategy,
                publisher,
                sessionRandom,
                visibilityMap
        );

        return new GameSession(
                snapshot.gameId(),
                snapshot.playerName(),
                snapshot.mazeId(),
                maze,
                snapshot.level(),
                state,
                hero,
                enemies,
                activeGems,
                turnEngine,
                hudProjector,
                eventLogListener,
                visibilityMap
        );
    }

    private void validateRequiredFields() {
        if (gameId == null || gameId.isBlank()) {
            throw new IllegalArgumentException("gameId must not be null or blank.");
        }
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("playerName must not be null or blank.");
        }
        if (mazeId == null || mazeId.isBlank()) {
            throw new IllegalArgumentException("mazeId must not be null or blank.");
        }
        if (maze == null) {
            throw new IllegalArgumentException("maze must not be null.");
        }
        if (level == null) {
            throw new IllegalArgumentException("level must not be null.");
        }
    }
}
