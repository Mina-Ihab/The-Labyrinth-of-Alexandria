package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.EnemyMoved;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameEventPublisher;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.VisibilityMap;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.strategy.EnemyMovementStrategy;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Orchestrates the turn-based game loop:
 * <ol>
 *     <li>Validate game status and hero move direction.</li>
 *     <li>Advance the hero and apply cell effects / initial collisions.</li>
 *     <li>Move each enemy according to the injected {@link EnemyMovementStrategy}.</li>
 *     <li>Re-check enemy collisions against the hero.</li>
 *     <li>Attempt to spawn a gem via {@link GemSpawner}.</li>
 *     <li>Publish domain events at each step to notify registered observers.</li>
 * </ol>
 */
public class TurnEngine {

    private final GameState state;
    private final Maze maze;
    private final Hero hero;
    private final List<Enemy> enemies;
    private final List<Gem> activeGems;
    private final CollisionResolver resolver;
    private final GemSpawner spawner;
    private final EnemyMovementStrategy enemyStrategy;
    private final GameEventPublisher eventPublisher;
    private final Random random;
    private final VisibilityMap visibilityMap;

    /**
     * Convenience constructor when enemy strategy, event publisher, and random source
     * are not explicitly supplied (useful for isolated unit tests).
     *
     * @param state      mutable game state.
     * @param maze       the maze grid.
     * @param hero       the player's hero.
     * @param enemies    list of patrolling enemies.
     * @param activeGems list of active gems on the board.
     * @param resolver   collision and cell-effect resolver.
     * @param spawner    gem spawner.
     */
    public TurnEngine(GameState state, Maze maze, Hero hero,
                      List<Enemy> enemies, List<Gem> activeGems,
                      CollisionResolver resolver, GemSpawner spawner) {
        this(state, maze, hero, enemies, activeGems, resolver, spawner,
                null, new GameEventPublisher(), new Random(state.getSeed()));
    }

    /**
     * Full constructor injecting all domain collaborators, including the enemy movement
     * strategy, event publisher, and seeded {@link Random}.
     *
     * @param state          mutable game state.
     * @param maze           the maze grid.
     * @param hero           the player's hero.
     * @param enemies        list of patrolling enemies.
     * @param activeGems     list of active gems on the board.
     * @param resolver       collision and cell-effect resolver.
     * @param spawner        gem spawner.
     * @param enemyStrategy  strategy governing enemy movement, or {@code null} to keep enemies stationary.
     * @param eventPublisher observer-pattern publisher for domain events.
     * @param random         seeded PRNG shared with enemy strategies.
     */
    public TurnEngine(GameState state, Maze maze, Hero hero,
                      List<Enemy> enemies, List<Gem> activeGems,
                      CollisionResolver resolver, GemSpawner spawner,
                      EnemyMovementStrategy enemyStrategy,
                      GameEventPublisher eventPublisher,
                      Random random) {
        this(state, maze, hero, enemies, activeGems, resolver, spawner,
                enemyStrategy, eventPublisher, random, null);
    }

    /**
     * Full constructor that also updates the session's discovered-cell map as the hero moves.
     *
     * @param state          mutable game state.
     * @param maze           the maze grid.
     * @param hero           the player's hero.
     * @param enemies        list of patrolling enemies.
     * @param activeGems     list of active gems on the board.
     * @param resolver       collision and cell-effect resolver.
     * @param spawner        gem spawner.
     * @param enemyStrategy  strategy governing enemy movement, or {@code null} to keep enemies stationary.
     * @param eventPublisher observer-pattern publisher for domain events.
     * @param random         seeded PRNG shared with enemy strategies.
     * @param visibilityMap  per-session discovered-cell state, or {@code null} when not tracked.
     */
    public TurnEngine(GameState state, Maze maze, Hero hero,
                      List<Enemy> enemies, List<Gem> activeGems,
                      CollisionResolver resolver, GemSpawner spawner,
                      EnemyMovementStrategy enemyStrategy,
                      GameEventPublisher eventPublisher,
                      Random random,
                      VisibilityMap visibilityMap) {
        this.state = state;
        this.maze = maze;
        this.hero = hero;
        this.enemies = enemies;
        this.activeGems = activeGems;
        this.resolver = resolver;
        this.spawner = spawner;
        this.enemyStrategy = enemyStrategy;
        this.eventPublisher = (eventPublisher != null) ? eventPublisher : new GameEventPublisher();
        this.random = (random != null) ? random : new Random(state.getSeed());
        this.visibilityMap = visibilityMap;
    }

    /**
     * Plays one turn: the hero moves, cell effects and collisions are resolved,
     * enemies move, collisions are checked again, and a gem may spawn.
     *
     * @param dir the direction the hero wants to move in
     * @throws GameFinishedException if the game is already WON or LOST
     * @throws IllegalMoveException  if the target is a wall or off the grid;
     *                               the turn is not consumed in this case
     */
    public void move(Direction dir) {
        if (state.getStatus() != GameStatus.PLAYING) {
            throw new GameFinishedException("The game is already finished.");
        }

        Position previousHeroPos = hero.getPosition();
        Position target = previousHeroPos.move(dir);

        // isWalkable is false for walls and for off-grid cells
        if (!maze.isWalkable(target)) {
            throw new IllegalMoveException("Cannot move " + dir + " from " + previousHeroPos);
        }

        // The turn only counts once the move is known to be legal
        state.setTurn(state.getTurn() + 1);
        hero.setPosition(target);
        eventPublisher.publish(new HeroMoved(previousHeroPos, target));
        updateVisibility();

        Position beforeHeroEffects = hero.getPosition();
        CollisionResult heroStep =
                resolver.resolveHeroStep(maze, hero, enemies, activeGems, state);
        publishCollisionEvents(heroStep, beforeHeroEffects);
        updateVisibility();

        if (state.getStatus() != GameStatus.PLAYING) {
            return;
        }

        moveEnemies();

        // A hero who already lost a life and respawned at ENTRANCE this turn cannot
        // lose a second life in the same turn.
        if (heroStep.lifeLossCause() == null) {
            Position beforeEnemyCollisions = hero.getPosition();
            CollisionResult enemyStep =
                    resolver.resolveEnemyCollisions(maze, hero, enemies, state);
            publishCollisionEvents(enemyStep, beforeEnemyCollisions);
            updateVisibility();

            if (state.getStatus() != GameStatus.PLAYING) {
                return;
            }
        }

        Optional<Gem> spawned = spawner.trySpawn(maze, hero, enemies, activeGems);
        spawned.ifPresent(gem -> eventPublisher.publish(new GemSpawned(gem)));
    }

    private void updateVisibility() {
        if (visibilityMap != null) {
            visibilityMap.update(hero.getPosition(), state.getTurn());
        }
    }

    /**
     * Advances each enemy one cell using {@link #enemyStrategy}, ensuring no two enemies
     * occupy the same cell and publishing {@link EnemyMoved} when an enemy's position changes.
     */
    private void moveEnemies() {
        if (enemyStrategy == null) {
            return;
        }
        for (Enemy enemy : enemies) {
            Position oldPos = enemy.getPosition();
            Position nextPos = enemyStrategy.nextPosition(enemy, hero, maze, enemies, random);
            if (nextPos != null && !nextPos.equals(oldPos) && !isOccupiedByOtherEnemy(enemy, nextPos)) {
                enemy.setPosition(nextPos);
                eventPublisher.publish(new EnemyMoved(oldPos, nextPos));
            }
        }
    }

    private boolean isOccupiedByOtherEnemy(Enemy movingEnemy, Position target) {
        for (Enemy other : enemies) {
            if (other != movingEnemy && other.getPosition().equals(target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Translates a {@link CollisionResult} into domain events and publishes them in order.
     * If a life was lost and the hero was returned to the entrance, a {@link HeroMoved}
     * event is also published so {@code HudProjector} updates the hero's position.
     */
    private void publishCollisionEvents(CollisionResult result, Position positionBeforeCheck) {
        if (result.teleportFrom() != null && result.teleportTo() != null) {
            eventPublisher.publish(new TeleportedThroughLoophole(result.teleportFrom(), result.teleportTo()));
        }
        if (result.collectedGem() != null) {
            eventPublisher.publish(new GemCollected(state.getGemsCollected(), hero.getLives()));
        }
        if (result.lifeLossCause() != null) {
            eventPublisher.publish(new LifeLost(result.lifeLossCause(), hero.getLives()));
            Position deathCell = (result.teleportTo() != null) ? result.teleportTo() : positionBeforeCheck;
            if (!hero.getPosition().equals(deathCell)) {
                eventPublisher.publish(new HeroMoved(deathCell, hero.getPosition()));
            }
        }
        if (result.resultingStatus() != GameStatus.PLAYING) {
            eventPublisher.publish(new GameEnded(result.resultingStatus()));
        }
    }
}
