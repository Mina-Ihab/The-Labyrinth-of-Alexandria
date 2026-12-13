import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Level } from '../models/level.model';
import { GameStateDto } from '../models/game-state-dto.model';
import { Direction } from '../models/direction.model';
import { HudDto } from '../models/hud-dto.model';
import { MoveResponseDTO } from '../models/move-response-dto.model';
import { MazeInfoDto } from '../models/maze-info-dto.model';
import { MazeDto } from '../models/maze-dto.model';
import { GameStatus } from '../models/game-status.model';
import { GameSummaryDto } from '../models/game-summary-dto.model';
import { MoveRequest } from '../models/move-request.model';
import { StartGameRequest } from '../models/start-game-request.model';

@Injectable({
  providedIn: 'root',
})
export class GameApiService {
  private http = inject(HttpClient);

  /**
   * Create a game with the selected maze, level, and visibility mode.
   * @param playerName the user's character name.
   * @param mazeId the selected maze id.
   * @param level the level of the game (easy, medium, or hard).
   * @param seed optional deterministic random seed.
   * @param fogOfWar whether to enable session-specific fog of war.
   */
  createGame(
    playerName: string,
    mazeId: string,
    level: Level,
    seed?: number,
    fogOfWar = false,
  ) {
    const body: StartGameRequest = { playerName, mazeId, level, fogOfWar };
    if (seed !== undefined) {
      body.seed = seed;
    }
    return this.http.post<GameStateDto>('/api/games', body);
  }

  /**
   * Get a specific game from the api directory.
   * @param gameId of the game to be retrieved.
   */
  getGame(gameId: string) {
    return this.http.get<GameStateDto>(`/api/games/${gameId}`);
  }

  /**
   * Send the character move to moves inside the game directory in the api.
   * @param gameId of the game in which the character moves.
   * @param direction of the movement of the character.
   */
  makeMove(gameId: string, direction: Direction) {
    const body: MoveRequest = {
      direction: direction,
    };

    return this.http.post<MoveResponseDTO>(`/api/games/${gameId}/moves`, body);
  }

  /**
   * Get a hud projector data from the api directory.
   * @param gameId of the game, to get its hud.
   */
  getHud(gameId: string) {
    return this.http.get<HudDto>(`/api/games/${gameId}/hud`);
  }

  /**
   * Restart game with its id.
   * @param gameId of the game to be restarted
   */
  restartGame(gameId: string) {
    return this.http.post<GameStateDto>(`/api/games/${gameId}/restart`, null);
  }

  /**
   * Explicitly persists the current game session on the server.
   * @param gameId of the game to save.
   */
  saveGame(gameId: string) {
    return this.http.post<GameStateDto>(`/api/games/${gameId}/save`, null);
  }

  /**
   * Delete a game from the api directory
   * @param gameId of the game to be deleted
   */
  deleteGame(gameId: string) {
    return this.http.delete<void>(`/api/games/${gameId}`);
  }

  /**
   * Get information about all the mazes.
   */
  listMazes() {
    return this.http.get<MazeInfoDto[]>(`/api/mazes`);
  }

  /**
   * Get specific maze by its id.
   * @param mazeId of the selected maze.
   */
  getMaze(mazeId: string) {
    return this.http.get<MazeDto>(`/api/mazes/${mazeId}`);
  }

  /**
   * Get all the game difficulty levels.
   */
  getLevels() {
    return this.http.get<Level[]>(`/api/levels`);
  }

  /**
   * Get all games, optionally filtered by their status.
   * @param status used to filter the game.
   */
  listGames(status?: GameStatus) {
    return this.http.get<GameSummaryDto[]>(`/api/games`, {
      params: status ? { status } : {},
    });
  }
}
