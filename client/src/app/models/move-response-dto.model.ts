import { GameStateDto } from './game-state-dto.model';
import { HudDto } from './hud-dto.model';

export interface MoveResponseDTO {
  gameState: GameStateDto;
  hud: HudDto;
}
