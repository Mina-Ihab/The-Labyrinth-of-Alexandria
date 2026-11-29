package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.GameEvent;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;

import java.util.ArrayList;
import java.util.List;

public class TurnEngine {
    private final GameState state;
    private final Maze maze;
    private final Hero hero;

    public TurnEngine(GameState state, Maze maze, Hero hero) {
        this.state = state;
        this.maze = maze;
        this.hero = hero;
    }

    public TurnResult move(Direction direction) {
        List<GameEvent> events = new ArrayList<>();

        if (state.getStatus() != GameStatus.PLAYING) {
            throw new GameFinishedException("The game is already finished");
        }

        Position current = hero.getPosition();
        Position next = new Position(current.x() + direction.dx(),
                                     current.y() + direction.dy());

        if (!maze.isWithinBounds(next)) {
            throw new IllegalMoveException("Cannot move outside the grid");
        }
        if (maze.cellAt(next) == CellType.WALL) {
            throw new IllegalMoveException("Cannot move into a wall");
        }

        hero.setPosition(next);
        state.setTurn(state.getTurn() + 1);

        return new TurnResult(state, events);
    }
}