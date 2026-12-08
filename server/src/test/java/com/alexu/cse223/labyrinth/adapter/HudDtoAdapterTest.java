package com.alexu.cse223.labyrinth.adapter;

import com.alexu.cse223.labyrinth.api.dto.HudDTO;
import com.alexu.cse223.labyrinth.domain.creation.GameSession;
import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.CellType;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link HudDtoAdapter} verifying HUD projection mapping and
 * nearest-exit compass bearing calculations.
 */
class HudDtoAdapterTest {

    private final HudDtoAdapter adapter = new HudDtoAdapter();

    @Test
    void computeBearingToNearestExitCoversCardinalDirections() {
        Position hero = new Position(4, 4);

        assertEquals(0.0, adapter.computeBearingToNearestExit(hero, List.of(new Position(4, 1))), 0.001);
        assertEquals(90.0, adapter.computeBearingToNearestExit(hero, List.of(new Position(7, 4))), 0.001);
        assertEquals(180.0, adapter.computeBearingToNearestExit(hero, List.of(new Position(4, 7))), 0.001);
        assertEquals(270.0, adapter.computeBearingToNearestExit(hero, List.of(new Position(1, 4))), 0.001);
    }

    @Test
    void computeBearingPicksClosestExitWhenMultipleExist() {
        Position hero = new Position(4, 4);
        Position farNorth = new Position(4, 0);
        Position nearEast = new Position(6, 4);

        double bearing = adapter.computeBearingToNearestExit(hero, List.of(farNorth, nearEast));
        assertEquals(90.0, bearing, 0.001);
    }

    @Test
    void toHudDtoAdaptsSessionHudProjectorAndRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> adapter.toHudDto(null));

        int size = 8;
        CellType[][] cells = new CellType[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                cells[y][x] = border ? CellType.WALL : CellType.FLOOR;
            }
        }
        cells[1][1] = CellType.ENTRANCE;
        cells[1][6] = CellType.EXIT; // Directly East of entrance (1,1)
        Maze maze = new Maze(size, size, cells, Map.of());

        GameSession session = new GameSessionBuilder()
                .gameId("hud-1")
                .playerName("Justin")
                .mazeId("maze-1")
                .maze(maze)
                .level(Level.HARD)
                .seed(99L)
                .build();

        HudDTO dto = adapter.toHudDto(session);

        assertEquals(3, dto.lives());
        assertEquals(new Position(1, 1), dto.position());
        assertEquals(0, dto.turn());
        assertEquals(90.0, dto.bearing(), 0.001);
        assertEquals(0, dto.gems());
        assertEquals(Level.HARD, dto.level());
    }
}
