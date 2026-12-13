package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.engine.TurnEngine;
import com.alexu.cse223.labyrinth.domain.events.EventLogListener;
import com.alexu.cse223.labyrinth.domain.events.HudProjector;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameState;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import com.alexu.cse223.labyrinth.domain.model.VisibilityMap;

import java.util.List;

/**
 * Aggregates all domain objects belonging to a single active or finished game session.
 * <p>
 * Constructed exclusively via {@link GameSessionBuilder} so that every session has
 * consistent wiring between its {@link TurnEngine}, {@link HudProjector}, and
 * {@link EventLogListener}.
 */
public class GameSession {

    private final String gameId;
    private final String playerName;
    private final String mazeId;
    private final Maze maze;
    private final Level level;
    private final GameState state;
    private final Hero hero;
    private final List<Enemy> enemies;
    private final List<Gem> activeGems;
    private final TurnEngine turnEngine;
    private final HudProjector hudProjector;
    private final EventLogListener eventLogListener;
    private final VisibilityMap visibilityMap;

    /**
     * Package-private constructor invoked by {@link GameSessionBuilder#build()}.
     *
     * @param gameId           unique session identifier.
     * @param playerName       name of the player.
     * @param mazeId           catalog identifier of the maze.
     * @param maze             the maze grid instance.
     * @param level            selected difficulty level.
     * @param state            mutable game state (turn, gems, status, seed).
     * @param hero             the player's hero.
     * @param enemies          list of patrolling enemies.
     * @param activeGems       list of currently spawned gems on the board.
     * @param turnEngine       the turn-execution engine for this session.
     * @param hudProjector     observer projecting domain events into HUD state.
     * @param eventLogListener observer buffering turn event messages.
     * @param visibilityMap    this session's discovered-cell state.
     */
    GameSession(String gameId,
                String playerName,
                String mazeId,
                Maze maze,
                Level level,
                GameState state,
                Hero hero,
                List<Enemy> enemies,
                List<Gem> activeGems,
                TurnEngine turnEngine,
                HudProjector hudProjector,
                EventLogListener eventLogListener,
                VisibilityMap visibilityMap) {
        this.gameId = gameId;
        this.playerName = playerName;
        this.mazeId = mazeId;
        this.maze = maze;
        this.level = level;
        this.state = state;
        this.hero = hero;
        this.enemies = enemies;
        this.activeGems = activeGems;
        this.turnEngine = turnEngine;
        this.hudProjector = hudProjector;
        this.eventLogListener = eventLogListener;
        this.visibilityMap = visibilityMap;
    }

    /**
     * @return the unique identifier of this game session.
     */
    public String getGameId() {
        return gameId;
    }

    /**
     * @return the player's display name.
     */
    public String getPlayerName() {
        return playerName;
    }

    /**
     * @return the catalog ID of the maze used in this session.
     */
    public String getMazeId() {
        return mazeId;
    }

    /**
     * @return the {@link Maze} layout for this session.
     */
    public Maze getMaze() {
        return maze;
    }

    /**
     * @return the selected difficulty {@link Level}.
     */
    public Level getLevel() {
        return level;
    }

    /**
     * @return the current {@link GameState}.
     */
    public GameState getState() {
        return state;
    }

    /**
     * @return the {@link Hero} entity.
     */
    public Hero getHero() {
        return hero;
    }

    /**
     * @return the list of {@link Enemy} entities patrolling the maze.
     */
    public List<Enemy> getEnemies() {
        return enemies;
    }

    /**
     * @return the list of active {@link Gem} entities currently on the board.
     */
    public List<Gem> getActiveGems() {
        return activeGems;
    }

    /**
     * @return the {@link TurnEngine} executing turns for this session.
     */
    public TurnEngine getTurnEngine() {
        return turnEngine;
    }

    /**
     * @return the {@link HudProjector} observer tracking HUD fields via domain events.
     */
    public HudProjector getHudProjector() {
        return hudProjector;
    }

    /**
     * @return the {@link EventLogListener} observer recording per-turn event descriptions.
     */
    public EventLogListener getEventLogListener() {
        return eventLogListener;
    }

    /**
     * @return the visibility state owned by this game session.
     */
    public VisibilityMap getVisibilityMap() {
        return visibilityMap;
    }
}
