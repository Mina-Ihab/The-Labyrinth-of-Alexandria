package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Random;

/** Easy level: wanders blindly, picking uniformly among the legal neighbours. */
public class RandomWalkStrategy implements EnemyMovementStrategy {

    /**
     * {@inheritDoc}
     * Stays in place when no neighbour is legal. The hero is ignored.
     */
    @Override
    public Position nextPosition(Enemy enemy, Hero hero, Maze maze,
                                 List<Enemy> enemies, Random random) {
        List<Position> options = LegalMoves.of(enemy, maze, enemies);
        if (options.isEmpty()) {
            return enemy.getPosition();
        }
        return options.get(random.nextInt(options.size()));
    }
}