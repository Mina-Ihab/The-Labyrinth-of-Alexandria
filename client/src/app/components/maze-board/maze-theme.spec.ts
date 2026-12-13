import { describe, expect, it } from 'vitest';
import { enemyKind, isCellDiscovered } from './maze-theme';

describe('maze theme helpers', () => {
  it('uses the same enemy sprite for every enemy at a given difficulty', () => {
    expect(enemyKind('EASY')).toBe('mummy');
    expect(enemyKind('MEDIUM')).toBe('scarab');
    expect(enemyKind('HARD')).toBe('guardian');
  });

  it('reveals every cell in normal mode and only server-discovered cells in fog mode', () => {
    const game = {
      fogOfWar: true,
      revealedCells: [[true, false]],
    };

    expect(isCellDiscovered(game, 0, 0)).toBe(true);
    expect(isCellDiscovered(game, 1, 0)).toBe(false);
    expect(isCellDiscovered({ ...game, fogOfWar: false }, 1, 0)).toBe(true);
    expect(isCellDiscovered(undefined, 0, 0)).toBe(false);
  });
});
