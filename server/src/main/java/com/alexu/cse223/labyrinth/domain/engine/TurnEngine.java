package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;

public class TurnEngine {

    private final GameState state;
    private final Maze maze;
    private final Hero hero;

    // TODO: RandomSource, enemies, gem spawner, event publisher
    public TurnEngine(GameState state, Maze maze, Hero hero) {
        this.state = state;
        this.maze = maze;
        this.hero = hero;
    }

    /**
     * Plays one turn. The hero moves one cell, the effect of the new cell is
     * applied, and the turn counter goes up by one.
     *
     * @param dir the direction the hero wants to move in
     * @throws GameFinishedException if the game is already WON or LOST
     * @throws IllegalMoveException  if the target cell is a wall or off the grid;
     *                               the turn is not consumed in this case
     */
    public void move(Direction dir) {
        if (state.isFinished()) {
            throw new GameFinishedException();
        }

        Position target = hero.getPosition().step(dir);

        // inBounds has to come first, otherwise getCell can run off the array
        if (!maze.inBounds(target) || maze.getCell(target) == CellType.WALL) {
            throw new IllegalMoveException(dir);
        }

        // the turn only counts once we know the move is legal
        state.nextTurn();
        hero.moveTo(target);
        applyCellEffect(target);

        // no need to move enemies if the hero just won or lost
        if (!state.isFinished()) {
            // TODO: moveEnemies();
            // TODO: checkCollisions();
            // TODO: maybeSpawnGem();
        }

        // TODO: publish events
    }

    private void applyCellEffect(Position pos) {
        switch (maze.getCell(pos)) {
            case WELL:
                loseLifeAndReset();
                break;
            case LOOPHOLE:
                teleport(pos);
                break;
            case EXIT:
                state.setStatus(GameStatus.WON);
                break;
            default:
                // FLOOR / ENTRANCE: nothing happens
                break;
        }
        // TODO: gem pickup
    }

    // The hero lands on the partner loophole and we stop there. We never call
    // applyCellEffect on the partner, so it can't send him straight back.
    // On his next move he leaves the cell, and if he steps on a loophole again
    // it works normally.
    private void teleport(Position from) {
        Position partner = maze.getPartner(from);
        hero.moveTo(partner);
        // TODO: publish TeleportedThroughLoophole
    }

    // Shared by wells now, and by enemy contact later (same rule).
    private void loseLifeAndReset() {
        hero.loseLife();
        hero.moveTo(maze.getEntrance());
        if (hero.getLives() <= 0) {
            state.setStatus(GameStatus.LOST);
        }
        // TODO: publish LifeLost
    }
}