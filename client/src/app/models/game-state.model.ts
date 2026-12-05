import { Position } from './position.model';
import { Level } from './level.model';

export type GameStatus = 'IN_PROGRESS' | 'WON' | 'LOST';

export interface GameState {
  gameId: string;
  status: GameStatus;
  level: Level;
  lives: number;
  turn: number;
  gems: number;
  hero: Position;
  enemies: Position[];
}