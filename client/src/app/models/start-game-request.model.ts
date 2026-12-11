import { Level } from './level.model';

export interface StartGameRequest {
  playerName: string;
  mazeId: string;
  level: Level;
  seed?: number;      // "?" means optional
  fogOfWar: boolean;
}