package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;

/** Hard level: runs a BFS to the hero every turn and takes the first step of the shortest path. */
public class ShortestPathChaseStrategy implements EnemyMovementStrategy {

    /**
     * {@inheritDoc}
     * Other enemies count as obstacles. If the hero cannot be reached (for example
     * he is standing on a loophole, which enemies may not enter) the enemy stays put.
     * The random source is not used.
     */
    @Override
    public Position nextPosition(Enemy enemy, Hero hero, Maze maze,
                                 List<Enemy> enemies, Random random) {
        Position start = enemy.getPosition();
        Position goal = hero.getPosition();
        if (start.equals(goal)) {
            return start;
        }

        // cameFrom doubles as the visited set
        Map<Position, Position> cameFrom = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        cameFrom.put(start, start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(goal)) {
                break;
            }
            for (Direction d : Direction.values()) {
                Position next = current.move(d);
                if (cameFrom.containsKey(next)) continue;
                if (!Enemy.canEnter(maze.cellAt(next))) continue;
                if (LegalMoves.occupiedByOther(next, enemy, enemies)) continue;
                cameFrom.put(next, current);
                queue.add(next);
            }
        }

        if (!cameFrom.containsKey(goal)) {
            return start;
        }

        // walk back from the goal until the cell right after the start
        Position step = goal;
        while (!cameFrom.get(step).equals(start)) {
            step = cameFrom.get(step);
        }
        return step;
    }
}