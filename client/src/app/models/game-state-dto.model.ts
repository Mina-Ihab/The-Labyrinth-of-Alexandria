import { Position } from './position.model';
import { GameStatus } from './game-status.model';
import { Level } from './level.model';

export interface GameStateDto {
  gameId: string;
  mazeId: string;
  status: GameStatus;
  level: Level;
  lives: number;
  turn: number;
  gems: number;
  elapsedSeconds?: number;
  score?: number;
  seed: number;
  hero: Position;
  enemies: Position[];
  gemsOnBoard: Position[];
  events: string[];
  fogOfWar: boolean;
  revealedCells: boolean[][];
}