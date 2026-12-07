package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.enums.Level;

import java.util.EnumMap;
import java.util.Map;

/** Maps each difficulty level to its movement strategy. */
public class StrategyRegistry {

    private final Map<Level, EnemyMovementStrategy> strategies = new EnumMap<>(Level.class);

    /**
     * Registers (or replaces) the strategy used for a level.
     *
     * @param level    the difficulty level
     * @param strategy the strategy enemies use on that level
     * @throws IllegalArgumentException if either argument is null
     */
    public void register(Level level, EnemyMovementStrategy strategy) {
        if (level == null || strategy == null) {
            throw new IllegalArgumentException("Level and strategy must not be null.");
        }
        strategies.put(level, strategy);
    }

    /**
     * @param level the difficulty level
     * @return the strategy registered for that level
     * @throws IllegalArgumentException if no strategy is registered for it
     */
    public EnemyMovementStrategy forLevel(Level level) {
        EnemyMovementStrategy strategy = strategies.get(level);
        if (strategy == null) {
            throw new IllegalArgumentException("No strategy registered for level " + level);
        }
        return strategy;
    }
}