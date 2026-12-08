package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Random;

/**
 * Medium level: if the hero is within the sensing radius, take the legal step
 * that gets closest by Manhattan distance; otherwise wander randomly.
 */
public class GreedyChaseStrategy implements EnemyMovementStrategy {

    private final int radius;
    private final RandomWalkStrategy wander = new RandomWalkStrategy();

    /**
     * @param radius sensing radius in Manhattan distance, must not be negative
     * @throws IllegalArgumentException if {@code radius} is negative
     */
    public GreedyChaseStrategy(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("Radius must be >= 0.");
        }
        this.radius = radius;
    }

    /**
     * {@inheritDoc}
     * Inside the radius the enemy only moves if a step really gets it closer,
     * so it can get stuck behind a wall (that is the weakness of greedy).
     */
    @Override
    public Position nextPosition(Enemy enemy, Hero hero, Maze maze,
                                 List<Enemy> enemies, Random random) {
        Position from = enemy.getPosition();
        int current = distance(from, hero.getPosition());

        if (current > radius) {
            return wander.nextPosition(enemy, hero, maze, enemies, random);
        }

        Position best = from;
        int bestDistance = current;
        for (Position option : LegalMoves.of(enemy, maze, enemies)) {
            int d = distance(option, hero.getPosition());
            if (d < bestDistance) {
                best = option;
                bestDistance = d;
            }
        }
        return best;
    }

    private int distance(Position a, Position b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }
}