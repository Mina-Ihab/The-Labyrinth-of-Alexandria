package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Random;

/**
 * Decides where an enemy goes on its next move. Each difficulty level has
 * its own implementation, so the engine never needs to know which one it uses.
 */
public interface EnemyMovementStrategy {

    /**
     * Picks the cell the enemy moves to this turn. The enemy is not moved here,
     * the caller applies the result.
     *
     * @param enemy   the enemy that is about to move
     * @param hero    the hero (used by the chasing strategies)
     * @param maze    the maze the enemy walks in
     * @param enemies all enemies, including this one, used to avoid sharing a cell
     * @param random  seeded random source (ignored by strategies that do not need it)
     * @return the next position, or the enemy's current position if it has no legal move
     */
    Position nextPosition(Enemy enemy, Hero hero, Maze maze,
                          List<Enemy> enemies, Random random);
}