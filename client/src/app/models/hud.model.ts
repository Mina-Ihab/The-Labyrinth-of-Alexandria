import { GameStatus } from './game-status.model';
import { Position } from './position.model';
import { LifeLossCause } from './life-loss-cause.model';

export interface Hud {
  heroPosition: Position;
  remainingLives: number;
  totalGemsCollected: number;
  gameStatus: GameStatus;
  LifeLossCause: LifeLossCause | null;
}
