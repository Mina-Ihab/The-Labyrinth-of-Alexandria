package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link GemSpawner} verifying seeded determinism, board caps,
 * probability bounds, and free-cell filtering.
 */
class GemSpawnerTest {

    /**
     * Builds a valid 8x8 maze: outer ring of WALLs, ENTRANCE at (1,1), EXIT at (6,6),
     * and FLOOR everywhere else inside.
     */
    private Maze createTestMaze() {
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
    void constructorRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new GemSpawner(null));
        assertThrows(IllegalArgumentException.class, () -> new GemSpawner(new Random(1L), -0.1, 3));
        assertThrows(IllegalArgumentException.class, () -> new GemSpawner(new Random(1L), 1.1, 3));
        assertThrows(IllegalArgumentException.class, () -> new GemSpawner(new Random(1L), Double.NaN, 3));
        assertThrows(IllegalArgumentException.class, () -> new GemSpawner(new Random(1L), 0.5, -1));
    }

    @Test
    void trySpawnNeverExceedsMaxGemsCap() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(maze.entrance());
        List<Enemy> enemies = List.of();
        // Pre-populate 3 gems (matching DEFAULT_MAX_GEMS = 3).
        List<Gem> activeGems = new ArrayList<>(List.of(
                new Gem(new Position(2, 1)),
                new Gem(new Position(3, 1)),
                new Gem(new Position(4, 1))
        ));

        // Even with probability 1.0, spawning must be skipped when cap is reached.
        GemSpawner spawner = new GemSpawner(new Random(42L), 1.0, 3);
        Optional<Gem> result = spawner.trySpawn(maze, hero, enemies, activeGems);

        assertTrue(result.isEmpty());
        assertEquals(3, activeGems.size());
    }

    @Test
    void trySpawnWithZeroProbabilityNeverSpawns() {
        Maze maze = createTestMaze();
        Hero hero = new Hero(maze.entrance());
        List<Gem> activeGems = new ArrayList<>();

        GemSpawner spawner = new GemSpawner(new Random(42L), 0.0, 3);
        for (int i = 0; i < 20; i++) {
            assertTrue(spawner.trySpawn(maze, hero, List.of(), activeGems).isEmpty());
        }
        assertTrue(activeGems.isEmpty());
    }

    @Test
    void trySpawnOnlyPlacesGemOnFreeFloorCell() {
        // Build an 8x8 maze where ONLY (2,1) and (3,1) are FLOOR; all other interior cells are WALL.
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                cells[y][x] = CellType.WALL;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][2] = CellType.FLOOR;
        cells[1][3] = CellType.FLOOR;
        cells[6][6] = CellType.EXIT;
        Maze maze = new Maze(size, size, cells, Map.of());

        Hero hero = new Hero(maze.entrance());
        // Occupy (2,1) with an enemy so (3,1) is the only free FLOOR cell.
        List<Enemy> enemies = List.of(new Enemy(new Position(2, 1)));
        List<Gem> activeGems = new ArrayList<>();

        GemSpawner spawner = new GemSpawner(new Random(99L), 1.0, 3);
        Optional<Gem> spawned = spawner.trySpawn(maze, hero, enemies, activeGems);

        assertTrue(spawned.isPresent());
        assertEquals(new Position(3, 1), spawned.get().getPosition());
        assertEquals(1, activeGems.size());
    }

    @Test
    void trySpawnReturnsEmptyWhenNoFreeFloorCellsExist() {
        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                cells[y][x] = CellType.WALL;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][2] = CellType.FLOOR;
        cells[6][6] = CellType.EXIT;
        Maze maze = new Maze(size, size, cells, Map.of());

        // Hero stands on the only FLOOR cell (x=2, y=1).
        Hero hero = new Hero(new Position(2, 1));
        List<Gem> activeGems = new ArrayList<>();

        GemSpawner spawner = new GemSpawner(new Random(7L), 1.0, 3);
        Optional<Gem> spawned = spawner.trySpawn(maze, hero, List.of(), activeGems);

        assertTrue(spawned.isEmpty());
    }

    @Test
    void sameSeedProducesIdenticalSpawnSequence() {
        Maze maze = createTestMaze();

        List<Position> run1 = runSpawnsWithSeed(maze, 12345L);
        List<Position> run2 = runSpawnsWithSeed(maze, 12345L);

        assertEquals(run1, run2);
        assertFalse(run1.isEmpty());
    }

    private List<Position> runSpawnsWithSeed(Maze maze, long seed) {
        GemSpawner spawner = new GemSpawner(new Random(seed), 1.0, 3);
        Hero hero = new Hero(maze.entrance());
        List<Gem> gems = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            spawner.trySpawn(maze, hero, List.of(), gems);
        }
        return gems.stream().map(Gem::getPosition).toList();
    }
}
