import { CellType } from '../../models/cell-type.model';
import { GameStateDto } from '../../models/game-state-dto.model';
import { MazeDto } from '../../models/maze-dto.model';

/**
 * Display-only helpers: they decide which picture is drawn on a cell.
 * They never decide anything about the rules of the game.
 *
 * Every choice comes from a hash of (x, y), so the same maze always looks
 * the same: nothing changes when the hero moves, and no Math.random() is used.
 */

/** What the board needs to draw one cell. */
export interface TileView {
  x: number;
  y: number;
  type: CellType;
  /** Extra CSS class that picks the tile image, e.g. 'floor-2' or 'wall-4'. */
  variant: string;
  /** Prop standing on a wall cell (vase, statue...), or null. */
  decor: string | null;
}

const PLAIN_FLOORS = 4;
const ORNATE_FLOORS = 5;
const DECOR = ['vase', 'urn', 'statue', 'lamp', 'pillar1', 'pillar2', 'rocks1', 'rocks2'];
const ENEMY_KINDS_BY_LEVEL = new Map([
  ['EASY', 'mummy'],
  ['MEDIUM', 'scarab'],
  ['HARD', 'guardian'],
]);
const GEM_KINDS = ['yellow', 'blue', 'purple'];

/** Small deterministic hash, the same result for the same (x, y, salt). */
function hash(x: number, y: number, salt: number): number {
  let h = Math.imul(x, 374761393) + Math.imul(y, 668265263) + Math.imul(salt, 362437);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return (h ^ (h >>> 16)) >>> 0;
}

/**
 * Builds the picture choices for the whole maze once, when the maze arrives.
 * @param maze the maze sent by the server.
 * @returns tiles[row][column], same shape as maze.cells.
 */
export function buildTiles(maze: MazeDto): TileView[][] {
  return maze.cells.map((row, y) =>
    row.map((type, x) => ({
      x,
      y,
      type,
      variant: variantFor(type, x, y) + ' ' + depthFor(maze, x, y),
      decor: type === 'WALL' ? decorFor(maze, x, y) : null,
    })),
  );
}

function variantFor(type: CellType, x: number, y: number): string {
  if (type === 'FLOOR') {
    // about 1 floor cell in 10 gets an ornate pattern, the rest are plain
    if (hash(x, y, 1) % 100 < 10) {
      return 'floor-d' + (hash(x, y, 2) % ORNATE_FLOORS);
    }
    return 'floor-' + (hash(x, y, 3) % PLAIN_FLOORS);
  }
  if (type === 'WALL') {
    // most walls are plain stone; niches (wall-1..4) and the arch (wall-5) are rarer,
    // so the walls do not look like a repeating pattern
    const r = hash(x, y, 4) % 100;
    if (r < 6) {
      return 'wall-5';
    }
    if (r < 62) {
      return 'wall-0';
    }
    return 'wall-' + (1 + (hash(x, y, 5) % 4));
  }
  return '';
}

/** 'face': wall seen from the front, 'top': wall seen from above, 'shaded': cell under a wall. */
function depthFor(maze: MazeDto, x: number, y: number): string {
  if (maze.cells[y][x] === 'WALL') {
    const below = maze.cells[y + 1]?.[x];
    return below !== undefined && below !== 'WALL' ? 'face' : 'top';
  }
  return maze.cells[y - 1]?.[x] === 'WALL' ? 'shaded' : '';
}

/**
 * Props only stand on walls, never on floor, so the player never mistakes
 * a decoration for something he cannot walk through.
 */
function decorFor(maze: MazeDto, x: number, y: number): string | null {
  const isOpen = (nx: number, ny: number) => {
    const cell = maze.cells[ny]?.[nx];
    return cell !== undefined && cell !== 'WALL';
  };
  const facing = isOpen(x, y + 1);
  if (!facing && !isOpen(x + 1, y) && !isOpen(x - 1, y) && !isOpen(x, y - 1)) {
    return null;
  }
  // torches at regular spacing on wall fronts
  if (facing && (x * 2 + y) % 7 === 0) {
    return 'brazier';
  }
  if (hash(x, y, 6) % 100 >= 22) {
    return null;
  }
  return DECOR[hash(x, y, 7) % DECOR.length];
}
/** Returns whether a cell's contents are visible in the selected game mode. */
export function isCellDiscovered(
  game: Pick<GameStateDto, 'fogOfWar' | 'revealedCells'> | undefined,
  x: number,
  y: number,
): boolean {
  return game !== undefined && (!game.fogOfWar || game.revealedCells?.[y]?.[x] === true);
}

/** Returns the sprite shared by every enemy in the selected difficulty. */
export function enemyKind(level: string): string {
  const kind = ENEMY_KINDS_BY_LEVEL.get(level);
  if (!kind) {
    throw new Error(`Unsupported enemy art difficulty: ${level}`);
  }
  return kind;
}

/**
 * @returns the gem colour for a gem lying on (x, y).
 */
export function gemKind(x: number, y: number): string {
  return GEM_KINDS[hash(x, y, 8) % GEM_KINDS.length];
}
