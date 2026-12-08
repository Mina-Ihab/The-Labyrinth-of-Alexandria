package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * Rules for where an enemy may step, shared by all strategies so the rule
 * is written once: no WALL / WELL / LOOPHOLE, and never onto another enemy.
 */
final class LegalMoves {

    private LegalMoves() {
    }

    /**
     * Lists the neighbouring cells the enemy may move to, in the fixed order of
     * {@link Direction#values()} so seeded runs are repeatable.
     *
     * @param enemy   the enemy that wants to move
     * @param maze    the maze
     * @param enemies all enemies, including this one
     * @return the legal target cells, empty if the enemy is boxed in
     */
    static List<Position> of(Enemy enemy, Maze maze, List<Enemy> enemies) {
        List<Position> result = new ArrayList<>();
        for (Direction d : Direction.values()) {
            Position next = enemy.getPosition().move(d);
            if (Enemy.canEnter(maze.cellAt(next)) && !occupiedByOther(next, enemy, enemies)) {
                result.add(next);
            }
        }
        return result;
    }

    /**
     * Checks whether a different enemy already stands on the cell.
     *
     * @param pos     the cell to check
     * @param self    the enemy asking (it does not block itself)
     * @param enemies all enemies
     * @return true if another enemy is on {@code pos}
     */
    static boolean occupiedByOther(Position pos, Enemy self, List<Enemy> enemies) {
        for (Enemy other : enemies) {
            if (other != self && other.getPosition().equals(pos)) {
                return true;
            }
        }
        return false;
    }
}