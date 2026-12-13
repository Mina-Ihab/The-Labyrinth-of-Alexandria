import { inject, Injectable } from '@angular/core';
import { BehaviorSubject, finalize, tap } from 'rxjs';
import { GameApiService } from './game-api.service';
import { AudioService } from './audio.service';
import { GameStateDto } from '../models/game-state-dto.model';
import { GameSummaryDto } from '../models/game-summary-dto.model';
import { GameStatus } from '../models/game-status.model';
import { HudDto } from '../models/hud-dto.model';
import { Direction } from '../models/direction.model';
import { Level } from '../models/level.model';

export interface EventLogEntry {
  turn: number;
  message: string;
}

@Injectable({
  providedIn: 'root',
})
export class GameStoreService {
  private readonly api = inject(GameApiService);
  private readonly audio = inject(AudioService);

  private readonly gameStateSubject = new BehaviorSubject<GameStateDto | null>(null);
  private readonly hudSubject = new BehaviorSubject<HudDto | null>(null);
  private readonly eventLogSubject = new BehaviorSubject<EventLogEntry[]>([]);
  private readonly savedGamesSubject = new BehaviorSubject<GameSummaryDto[]>([]);
  private readonly loadingSubject = new BehaviorSubject<boolean>(false);
  private readonly errorSubject = new BehaviorSubject<string | null>(null);
  private readonly playerNameSubject = new BehaviorSubject<string>('');

  readonly gameState$ = this.gameStateSubject.asObservable();
  readonly hud$ = this.hudSubject.asObservable();
  readonly eventLog$ = this.eventLogSubject.asObservable();
  readonly savedGames$ = this.savedGamesSubject.asObservable();
  readonly loading$ = this.loadingSubject.asObservable();
  readonly error$ = this.errorSubject.asObservable();
  readonly playerName$ = this.playerNameSubject.asObservable();

  adoptGame(state: GameStateDto): void {
    this.errorSubject.next(null);
    this.gameStateSubject.next(state);
    this.eventLogSubject.next([
      { turn: state.turn, message: `GAME_STARTED: ${state.mazeId} (${state.level})` },
    ]);
    this.refreshHud(state.gameId);
  }

  setPlayerName(name: string): void {
    this.playerNameSubject.next(name);
  }

  startGame(
    playerName: string,
    mazeId: string,
    level: Level,
    seed?: number,
    fogOfWar = false,
  ): void {
    this.loadingSubject.next(true);
    this.errorSubject.next(null);
    this.playerNameSubject.next(playerName);

    this.api
      .createGame(playerName, mazeId, level, seed, fogOfWar)
      .pipe(
        tap((state) => {
          this.adoptGame(state);
        }),
        finalize(() => this.loadingSubject.next(false))
      )
      .subscribe({
        error: (err) => this.handleError(err),
      });
  }

  move(direction: Direction): void {
    const current = this.gameStateSubject.value;
    if (!current || this.loadingSubject.value) {
      return;
    }

    this.loadingSubject.next(true);
    this.errorSubject.next(null);

    this.api
      .makeMove(current.gameId, direction)
      .pipe(finalize(() => this.loadingSubject.next(false)))
      .subscribe({
        next: (response) => {
          this.gameStateSubject.next(response.gameState);
          this.hudSubject.next(response.hud);
          this.appendEvents(response.gameState.turn, response.gameState.events);
        },
        error: (err) => this.handleError(err),
      });
  }

  restartGame(): void {
    const current = this.gameStateSubject.value;
    if (!current || this.loadingSubject.value) {
      return;
    }

    this.loadingSubject.next(true);
    this.errorSubject.next(null);

    this.api
      .restartGame(current.gameId)
      .pipe(finalize(() => this.loadingSubject.next(false)))
      .subscribe({
        next: (state) => {
          this.gameStateSubject.next(state);
          this.eventLogSubject.next([
            { turn: 0, message: `GAME_RESTARTED: ${state.mazeId} (${state.level})` },
          ]);
          this.refreshHud(state.gameId);
        },
        error: (err) => this.handleError(err),
      });
  }

  refreshHud(gameId: string): void {
    this.api.getHud(gameId).subscribe({
      next: (hud) => this.hudSubject.next(hud),
      error: (err) => this.handleError(err),
    });
  }

  reportError(err: unknown): void {
    this.handleError(err);
  }

  clearError(): void {
    this.errorSubject.next(null);
  }

  resetStore(): void {
    this.gameStateSubject.next(null);
    this.hudSubject.next(null);
    this.eventLogSubject.next([]);
    this.loadingSubject.next(false);
    this.errorSubject.next(null);
    this.playerNameSubject.next('');
  }

  refreshSavedGames(status: GameStatus = 'PLAYING'): void {
    this.api.listGames(status).subscribe({
      next: (games) => this.savedGamesSubject.next(games),
      error: (err) => this.handleError(err),
    });
  }

  saveCurrentGame(): void {
    const current = this.gameStateSubject.value;
    if (!current || this.loadingSubject.value) {
      return;
    }

    this.errorSubject.next(null);
    this.api.saveGame(current.gameId).subscribe({
      next: (state) => {
        this.eventLogSubject.next([
          { turn: state.turn, message: `GAME_SAVED: ${state.mazeId} (T${state.turn})` },
          ...this.eventLogSubject.value,
        ]);
        this.refreshSavedGames('PLAYING');
      },
      error: (err) => this.handleError(err),
    });
  }

  loadGame(gameId: string): void {
    if (this.loadingSubject.value) {
      return;
    }

    this.loadingSubject.next(true);
    this.errorSubject.next(null);

    this.api
      .getGame(gameId)
      .pipe(finalize(() => this.loadingSubject.next(false)))
      .subscribe({
        next: (state) => {
          this.adoptGame(state);
          this.eventLogSubject.next([
            { turn: state.turn, message: `GAME_LOADED: ${state.mazeId} (${state.level})` },
          ]);
        },
        error: (err) => this.handleError(err),
      });
  }

  deleteSavedGame(gameId: string): void {
    this.api.deleteGame(gameId).subscribe({
      next: () => {
        this.savedGamesSubject.next(
          this.savedGamesSubject.value.filter((g) => g.gameId !== gameId)
        );
      },
      error: (err) => this.handleError(err),
    });
  }

  private appendEvents(turn: number, events: string[]): void {
    if (!events || events.length === 0) {
      return;
    }
    events.forEach((message) => this.playSfxFor(message));
    const newEntries: EventLogEntry[] = events.map((message) => ({ turn, message }));
    this.eventLogSubject.next([...newEntries.reverse(), ...this.eventLogSubject.value]);
  }

  private playSfxFor(message: string): void {
    if (message.startsWith('LIFE_LOST: ENEMY')) {
      this.audio.playSfx('damage');
    } else if (message.startsWith('LIFE_LOST: WELL')) {
      this.audio.playSfx('well-lose');
    } else if (message.startsWith('GEM_COLLECTED')) {
      this.audio.playSfx('gem');
    } else if (message.startsWith('TELEPORTED')) {
      this.audio.playSfx('loophole');
    } else if (message.startsWith('GAME_ENDED') && message.toUpperCase().includes('WON')) {
      this.audio.playSfx('win');
    }
  }

  private handleError(err: unknown): void {
    const message =
      (err as { error?: { message?: string }; message?: string })?.error?.message ??
      (err as { message?: string })?.message ??
      'Unexpected server error';
    this.errorSubject.next(message);
  }
}