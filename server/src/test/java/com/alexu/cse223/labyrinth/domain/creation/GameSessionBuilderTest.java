package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Direction;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link GameSessionBuilder} verifying required-field validation,
 * deterministic seeded assembly, observer subscription wiring, and optional settings.
 */
class GameSessionBuilderTest {

    private Maze createOpenMaze() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                cells[y][x] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[6][6] = CellType.EXIT;
        return new Maze(size, size, cells, Map.of());
    }

    @Test
    void buildRejectsMissingRequiredFields() {
        Maze maze = createOpenMaze();

        assertThrows(IllegalArgumentException.class, () -> new GameSessionBuilder()
                .playerName("Alice").mazeId("m1").maze(maze).level(Level.EASY).build());
        assertThrows(IllegalArgumentException.class, () -> new GameSessionBuilder()
                .gameId("g1").mazeId("m1").maze(maze).level(Level.EASY).build());
        assertThrows(IllegalArgumentException.class, () -> new GameSessionBuilder()
                .gameId("g1").playerName("Alice").maze(maze).level(Level.EASY).build());
        assertThrows(IllegalArgumentException.class, () -> new GameSessionBuilder()
                .gameId("g1").playerName("Alice").mazeId("m1").level(Level.EASY).build());
        assertThrows(IllegalArgumentException.class, () -> new GameSessionBuilder()
                .gameId("g1").playerName("Alice").mazeId("m1").maze(maze).build());
    }

    @Test
    void buildWithFixedSeedProducesIdenticalSessionsAndWiresObservers() {
        Maze maze = createOpenMaze();

        GameSession session1 = new GameSessionBuilder()
                .gameId("g1")
                .playerName("Justin")
                .mazeId("maze-1")
                .maze(maze)
                .level(Level.MEDIUM)
                .seed(12345L)
                .gemRate(1.0)
                .maxGems(3)
                .build();

        GameSession session2 = new GameSessionBuilder()
                .gameId("g2")
                .playerName("Justin")
                .mazeId("maze-1")
                .maze(maze)
                .level(Level.MEDIUM)
                .seed(12345L)
                .gemRate(1.0)
                .maxGems(3)
                .build();

        assertEquals(3, session1.getEnemies().size());
        assertEquals(
                session1.getEnemies().stream().map(e -> e.getPosition()).toList(),
                session2.getEnemies().stream().map(e -> e.getPosition()).toList()
        );

        session1.getTurnEngine().move(Direction.RIGHT);
        List<String> events = session1.getEventLogListener().drainEvents();

        assertFalse(events.isEmpty());
        assertTrue(events.stream().anyMatch(e -> e.startsWith("HERO_MOVED:")));
        assertEquals(new Position(2, 1), session1.getHudProjector().getHeroPosition());
        assertTrue(session1.getEventLogListener().drainEvents().isEmpty(), "drainEvents should clear buffer");
    }

    @Test
    void buildGeneratesSeedWhenOmittedAndRespectsCustomEnemyCount() {
        Maze maze = createOpenMaze();

        GameSession session = new GameSessionBuilder()
                .gameId("g-auto")
                .playerName("Explorer")
                .mazeId("maze-1")
                .maze(maze)
                .level(Level.EASY)
                .enemyCount(1)
                .build();

        assertEquals(1, session.getEnemies().size());
        assertEquals(GameStatus.PLAYING, session.getState().getStatus());
        assertNotNull(session.getTurnEngine());
        long seed = session.getState().getSeed();
        assertTrue(seed >= 1L && seed <= 9_007_199_254_740_991L,
                "Generated seed should be within JavaScript safe integer bounds");
    }

    @Test
    void fogOfWarIsSessionScopedAndUpdatesAfterAcceptedMoves() {
        GameSession session = new GameSessionBuilder()
                .gameId("g-fog")
                .playerName("Explorer")
                .mazeId("maze-1")
                .maze(createOpenMaze())
                .level(Level.EASY)
                .seed(42L)
                .enemyCount(0)
                .gemRate(0.0)
                .fogOfWar(true)
                .build();

        boolean[][] initialView = session.getVisibilityMap().discoveredCells(0);
        assertTrue(session.getVisibilityMap().isFogOfWarEnabled());
        assertTrue(initialView[1][3]);
        assertFalse(initialView[1][4]);
        assertFalse(initialView[6][6]);

        session.getTurnEngine().move(Direction.RIGHT);

        boolean[][] updatedView = session.getVisibilityMap()
                .discoveredCells(session.getState().getTurn());
        assertTrue(updatedView[1][4]);
        assertEquals(1, session.getState().getTurn());
    }
}
