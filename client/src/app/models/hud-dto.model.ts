import { Position } from './position.model';
import { Level } from './level.model';

export interface HudDto {
  lives: number;
  position: Position;
  turn: number;
  bearing: number;    // degrees, from the hero to the nearest exit
  gems: number;
  level: Level;
}