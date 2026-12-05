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
            hero.setJustTeleported(false);
            state.setStatus(GameStatus.WON);
            return new CollisionResult(null, null, null, null, GameStatus.WON);
        }

        // 2. Check WELL: hero loses 1 life, returns to ENTRANCE, and loses if lives reach 0.
        if (cellType == CellType.WELL) {
            applyLifeLoss(maze, hero, state);
            return new CollisionResult(LifeLossCause.WELL, null, null, null, state.getStatus());
        }

        // 3. Check LOOPHOLE: teleport to partner unless hero just arrived via teleportation.
        Position teleportFrom = null;
        Position teleportTo = null;
        if (cellType == CellType.LOOPHOLE) {
            if (!hero.isJustTeleported()) {
                Position partner = maze.loopholePartner(heroPos);
                if (partner != null) {
                    teleportFrom = heroPos;
                    teleportTo = partner;
                    hero.setPosition(partner);
                    // Mark justTeleported = true so arriving at the partner does not immediately
                    // bounce the hero back to the original loophole.
                    hero.setJustTeleported(true);
                    heroPos = partner;
                }
            } else {
                // Hero already arrived via loophole; clear the flag without re-triggering.
                hero.setJustTeleported(false);
            }
        } else {
            // Stepping onto any non-loophole cell clears the teleportation guard for future moves.
            hero.setJustTeleported(false);
        }

        // 4. Check GEM pickup: if a gem is at the hero's current cell, collect it.
        Gem collectedGem = collectGemAt(heroPos, hero, activeGems, state);

        // 5. Check ENEMY contact: if an enemy occupies the hero's current cell, lose 1 life.
        if (isEnemyAt(heroPos, enemies)) {
            applyLifeLoss(maze, hero, state);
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
            applyLifeLoss(maze, hero, state);
            return new CollisionResult(LifeLossCause.ENEMY, null, null, null, state.getStatus());
        }

        return CollisionResult.none(state.getStatus());
    }

    // Applies the shared life-loss rule: decrement lives, return hero to ENTRANCE,
    // reset teleportation guard, and transition to LOST if no lives remain.
    private void applyLifeLoss(Maze maze, Hero hero, GameState state) {
        hero.loseLife();
        hero.setPosition(maze.entrance());
        hero.setJustTeleported(false);

        if (hero.getLives() <= 0) {
            state.setStatus(GameStatus.LOST);
        }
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
