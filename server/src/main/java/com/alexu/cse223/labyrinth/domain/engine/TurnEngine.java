package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.exceptions.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.exceptions.IllegalMoveException;

import java.util.List;

public class TurnEngine {

    private final GameState state;
    private final Maze maze;
    private final Hero hero;
    private final List<Enemy> enemies;
    private final List<Gem> activeGems;
    private final CollisionResolver resolver;
    private final GemSpawner spawner;

    // everything is injected so tests can control enemies and the seeded Random
    public TurnEngine(GameState state, Maze maze, Hero hero,
                      List<Enemy> enemies, List<Gem> activeGems,
                      CollisionResolver resolver, GemSpawner spawner) {
        this.state = state;
        this.maze = maze;
        this.hero = hero;
        this.enemies = enemies;
        this.activeGems = activeGems;
        this.resolver = resolver;
        this.spawner = spawner;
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

        Position target = hero.getPosition().move(dir);

        // isWalkable is false for walls and for off-grid cells
        if (!maze.isWalkable(target)) {
            throw new IllegalMoveException("Cannot move " + dir + " from " + hero.getPosition());
        }

        // the turn only counts once the move is known to be legal
        state.setTurn(state.getTurn() + 1);
        hero.setPosition(target);

        CollisionResult heroStep =
                resolver.resolveHeroStep(maze, hero, enemies, activeGems, state);
        // TODO: publish events from heroStep

        if (state.getStatus() != GameStatus.PLAYING) {
            return;
        }

        // TODO: moveEnemies() once the strategies exist
        CollisionResult enemyStep =
                resolver.resolveEnemyCollisions(maze, hero, enemies, state);
        // TODO: publish events from enemyStep

        if (state.getStatus() != GameStatus.PLAYING) {
            return;
        }

        spawner.trySpawn(maze, hero, enemies, activeGems);
        // TODO: publish GemSpawned
    }
}