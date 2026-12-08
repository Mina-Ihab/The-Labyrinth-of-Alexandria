import { GameStatus } from './game-status.model';
import { Level } from './level.model';

export interface GameSummaryDto {
  gameId: string;
  playerName: string;
  mazeId: string;
  level: Level;
  status: GameStatus;
  turn: number;
  lives: number;
  gems: number;
}