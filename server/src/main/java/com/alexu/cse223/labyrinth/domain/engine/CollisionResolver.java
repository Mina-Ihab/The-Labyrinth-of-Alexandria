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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Resolves all cell effects and entity collisions during a turn:
 * <ul>
 *     <li>Winning when the hero steps onto an {@link CellType#EXIT}.</li>
 *     <li>Losing a life and returning to {@link CellType#ENTRANCE} on a {@link CellType#WELL} or {@link Enemy} contact.</li>
 *     <li>Teleporting through a {@link CellType#LOOPHOLE} without re-triggering the destination partner.</li>
 *     <li>Picking up a {@link Gem} (gaining 1 life up to {@link Hero#MAX_LIVES} and incrementing gems collected).</li>
 *     <li>Transitioning {@link GameState} to {@link GameStatus#LOST} when lives reach {@code 0}.</li>
 * </ul>
 */
public class CollisionResolver {

    /**
     * Resolves the effects of the hero's newly entered cell and any immediate enemy collision
     * right after the hero moves.
     *
     * @param maze       the current maze.
     * @param hero       the hero whose position was just updated.
     * @param enemies    all active enemies in the maze.
     * @param activeGems the mutable list of gems currently on the board; a collected gem is removed.
     * @param state      the mutable game state (status and gemsCollected may be updated).
     * @return a {@link CollisionResult} describing what happened during this step.
     * @throws IllegalArgumentException if any argument is null.
     */
    public CollisionResult resolveHeroStep(
            Maze maze,
            Hero hero,
            List<Enemy> enemies,
            List<Gem> activeGems,
            GameState state
    ) {
        validateInputs(maze, hero, enemies, activeGems, state);

        // If the game is already over, do not mutate anything.
        if (state.getStatus() != GameStatus.PLAYING) {
            return CollisionResult.none(state.getStatus());
        }

        Position heroPos = hero.getPosition();
        CellType cellType = maze.cellAt(heroPos);

        // 1. Check EXIT first: reaching an exit immediately wins the game.
        if (cellType == CellType.EXIT) {
            state.setStatus(GameStatus.WON);
            return new CollisionResult(null, null, null, null, GameStatus.WON);
        }

        // 2. Check WELL: hero loses 1 life, returns to ENTRANCE, and loses if lives reach 0.
        if (cellType == CellType.WELL) {
            applyLifeLoss(enemies, maze, hero, state);
            return new CollisionResult(LifeLossCause.WELL, null, null, null, state.getStatus());
        }

        // 3. Check LOOPHOLE: teleport to partner. Because resolveHeroStep runs once per move,
        // arriving at the partner cell never re-triggers teleportation, while stepping onto
        // an adjacent loophole on the next turn teleports normally.
        Position teleportFrom = null;
        Position teleportTo = null;
        if (cellType == CellType.LOOPHOLE) {
            Position partner = maze.loopholePartner(heroPos);
            if (partner != null) {
                teleportFrom = heroPos;
                teleportTo = partner;
                hero.setPosition(partner);
                heroPos = partner;
            }
        }

        // 4. Check GEM pickup: if a gem is at the hero's current cell, collect it.
        Gem collectedGem = collectGemAt(heroPos, hero, activeGems, state);

        // 5. Check ENEMY contact: if an enemy occupies the hero's current cell, lose 1 life.
        if (isEnemyAt(heroPos, enemies)) {
            applyLifeLoss(enemies, maze, hero, state);
            return new CollisionResult(
                    LifeLossCause.ENEMY,
                    collectedGem,
                    teleportFrom,
                    teleportTo,
                    state.getStatus()
            );
        }

        return new CollisionResult(null, collectedGem, teleportFrom, teleportTo, state.getStatus());
    }

    /**
     * Re-checks hero-vs-enemy collisions after all enemies have moved for the turn.
     *
     * @param maze    the current maze (used to look up {@link Maze#entrance()} on life loss).
     * @param hero    the hero.
     * @param enemies all active enemies after their movement step.
     * @param state   the mutable game state (status becomes {@link GameStatus#LOST} if lives reach 0).
     * @return a {@link CollisionResult} indicating {@link LifeLossCause#ENEMY} if a collision occurred.
     * @throws IllegalArgumentException if any argument is null.
     */
    public CollisionResult resolveEnemyCollisions(
            Maze maze,
            Hero hero,
            List<Enemy> enemies,
            GameState state
    ) {
        if (maze == null || hero == null || enemies == null || state == null) {
            throw new IllegalArgumentException("Maze, hero, enemies, and state must not be null.");
        }

        // Do not process collisions if the game has already ended.
        if (state.getStatus() != GameStatus.PLAYING) {
            return CollisionResult.none(state.getStatus());
        }

        if (isEnemyAt(hero.getPosition(), enemies)) {
            applyLifeLoss(enemies, maze, hero, state);
            return new CollisionResult(LifeLossCause.ENEMY, null, null, null, state.getStatus());
        }

        return CollisionResult.none(state.getStatus());
    }

    // Applies the shared life-loss rule: decrement lives, return hero to ENTRANCE,
    // safely respawn enemies, and transition to LOST if no lives remain.
    private void applyLifeLoss(List<Enemy> enemies, Maze maze, Hero hero, GameState state) {
        hero.loseLife();
        hero.setPosition(maze.entrance());

        List<Position> reservedPositions = new ArrayList<>(enemies.size());
        for (Enemy enemy : enemies) {
            Position startingPosition = enemy.getStartingPos();
            Position respawnPosition = isAvailableRespawnPosition(
                    startingPosition, maze, reservedPositions)
                    ? startingPosition
                    : findSafeRespawnPosition(startingPosition, maze, reservedPositions);
            if (respawnPosition == null) {
                throw new IllegalStateException("No safe floor cell is available to respawn an enemy.");
            }
            enemy.setPosition(respawnPosition);
            reservedPositions.add(respawnPosition);
        }

        if (hero.getLives() <= 0) {
            state.setStatus(GameStatus.LOST);
        }
    }

    private Position findSafeRespawnPosition(
            Position preferredPosition,
            Maze maze,
            List<Position> reservedPositions
    ) {
        Position best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                Position candidate = new Position(x, y);
                if (!isAvailableRespawnPosition(candidate, maze, reservedPositions)) {
                    continue;
                }
                int distance = candidate.manhattanDistanceTo(preferredPosition);
                if (distance < bestDistance) {
                    best = candidate;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    private boolean isAvailableRespawnPosition(
            Position position,
            Maze maze,
            List<Position> reservedPositions
    ) {
        return Enemy.isSafeSpawnPosition(position, maze.entrance())
                && maze.cellAt(position) == CellType.FLOOR
                && !reservedPositions.contains(position);
    }

    // Finds and removes a gem at the given position, granting 1 life (capped at Hero.MAX_LIVES)
    // and incrementing the total gems collected counter in GameState.
    private Gem collectGemAt(Position position, Hero hero, List<Gem> activeGems, GameState state) {
        Iterator<Gem> iterator = activeGems.iterator();
        while (iterator.hasNext()) {
            Gem gem = iterator.next();
            if (gem.getPosition().equals(position)) {
                iterator.remove();
                hero.gainLife();
                state.setGemsCollected(state.getGemsCollected() + 1);
                return gem;
            }
        }
        return null;
    }

    // Returns true if any enemy in the list currently occupies the given position.
    private boolean isEnemyAt(Position position, List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.getPosition().equals(position)) {
                return true;
            }
        }
        return false;
    }

    private void validateInputs(
            Maze maze,
            Hero hero,
            List<Enemy> enemies,
            List<Gem> activeGems,
            GameState state
    ) {
        if (maze == null || hero == null || enemies == null || activeGems == null || state == null) {
            throw new IllegalArgumentException("Maze, hero, enemies, activeGems, and state must not be null.");
        }
    }
}
