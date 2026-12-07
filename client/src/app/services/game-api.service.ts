import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Level } from '../models/level.model';
import { GameState } from '../models/game-state.model';
import { Direction } from '../models/direction.model';
import { Hud } from '../models/hud.model';

@Injectable({
  providedIn: 'root'
})
export class GameApiService {
  private http = inject(HttpClient);

  /**
   * Create new game with the maze id and the level of the game.
   * @param mazeId the selected maze id.
   * @param level the level of the game (easy, medium, or hard).
   */
  createGame(mazeId: string, level: Level) {
    const body = {
      mazeId: mazeId,
      level: level
    };
    return this.http.post<GameState>('/api/games', body);
  }

  /**
   * Get a specific game from the api directory.
   * @param gameId of the game to be retrieved.
   */
  getGame(gameId: string) {
    return this.http.get<GameState>(`/api/games/${gameId}`);
  }

  /**
   * Send the character move to moves inside the game directory in the api.
   * @param gameId of the game in which the character moves.
   * @param direction of the movement of the character.
   */
  makeMove(gameId: string, direction: Direction) {
    const body = {
      direction: direction
    };

    return this.http.post<GameState>(`/api/games/${gameId}/moves`, body);
  }

  /**
   * Get a hud projector data from the api directory.
   * @param gameId of the game, to get its hud.
   */
  getHud(gameId: string) {
    return this.http.get<Hud>(`/api/games/${gameId}/hud`);
  }

  /**
   * Restart game with its id.
   * @param gameId of the game to be restarted
   */
  restartGame(gameId: string) {
    return this.http.post<GameState>(`/api/games/${gameId}/restart`, null);
  }

  /**
   * Delete a game from the api directory
   * @param gameId of the game to be deleted
   */
  deleteGame(gameId: string) {
    return this.http.delete<void>(`/api/games/${gameId}`);
  }
}
