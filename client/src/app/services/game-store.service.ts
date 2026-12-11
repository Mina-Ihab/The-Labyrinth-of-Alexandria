import { inject, Injectable } from '@angular/core';
import { BehaviorSubject, finalize, tap } from 'rxjs';
import { GameApiService } from './game-api.service';
import { GameStateDto } from '../models/game-state-dto.model';
import { HudDto } from '../models/hud-dto.model';
import { Direction } from '../models/direction.model';
import { Level } from '../models/level.model';

export interface EventLogEntry {
  turn: number;
  message: string;
}

/**
 * Centralized RxJS BehaviorSubject store managing the active game session's
 * state, HUD snapshot, accumulated event log, and request error/loading flags.
 */
@Injectable({
  providedIn: 'root',
})
export class GameStoreService {
  private readonly api = inject(GameApiService);

  private readonly gameStateSubject = new BehaviorSubject<GameStateDto | null>(null);
  private readonly hudSubject = new BehaviorSubject<HudDto | null>(null);
  private readonly eventLogSubject = new BehaviorSubject<EventLogEntry[]>([]);
  private readonly loadingSubject = new BehaviorSubject<boolean>(false);
  private readonly errorSubject = new BehaviorSubject<string | null>(null);

  /** Observable stream of the latest {@link GameStateDto}. */
  readonly gameState$ = this.gameStateSubject.asObservable();

  /** Observable stream of the latest server-projected {@link HudDto}. */
  readonly hud$ = this.hudSubject.asObservable();

  /** Observable stream of domain event entries recorded across turns. */
  readonly eventLog$ = this.eventLogSubject.asObservable();

  /** Observable flag indicating an in-flight API call. */
  readonly loading$ = this.loadingSubject.asObservable();

  /** Observable stream of the latest API error message, if any. */
  readonly error$ = this.errorSubject.asObservable();

  /**
   * Adopts an already-created {@link GameStateDto} (e.g., emitted by StartGameForm),
   * initializes the event log, and fetches the initial HUD snapshot.
   *
   * @param state the newly created game state returned by the server.
   */
  adoptGame(state: GameStateDto): void {
    this.errorSubject.next(null);
    this.gameStateSubject.next(state);
    this.eventLogSubject.next([
      { turn: state.turn, message: `GAME_STARTED: ${state.mazeId} (${state.level})` },
    ]);
    this.refreshHud(state.gameId);
  }

  /**
   * Starts a new game session and fetches its initial HUD snapshot.
   *
   * @param playerName display name of the player.
   * @param mazeId     catalog ID of the chosen maze.
   * @param level      selected difficulty level.
   * @param seed       optional seed for deterministic replay.
   * @param fogOfWar   whether to enable fog of war for this session.
   */
  startGame(
    playerName: string,
    mazeId: string,
    level: Level,
    seed?: number,
    fogOfWar = false,
  ): void {
    this.loadingSubject.next(true);
    this.errorSubject.next(null);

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

  /**
   * Dispatches one player move to the server, updating state, HUD, and event log.
   *
   * @param direction movement direction (`UP`, `DOWN`, `LEFT`, `RIGHT`).
   */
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

  /**
   * Restarts the active game session with its original maze, level, and seed.
   */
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

  /**
   * Refreshes the HUD snapshot from the server for the given game ID.
   *
   * @param gameId active session ID.
   */
  refreshHud(gameId: string): void {
    this.api.getHud(gameId).subscribe({
      next: (hud) => this.hudSubject.next(hud),
      error: (err) => this.handleError(err),
    });
  }

  /**
   * Surfaces an external API or loading error through the centralized error$ stream.
   *
   * @param err error object or message to display.
   */
  reportError(err: unknown): void {
    this.handleError(err);
  }

  /**
   * Clears the current error banner message.
   */
  clearError(): void {
    this.errorSubject.next(null);
  }

  /**
   * Resets all store subjects back to their initial empty state.
   */
  resetStore(): void {
    this.gameStateSubject.next(null);
    this.hudSubject.next(null);
    this.eventLogSubject.next([]);
    this.loadingSubject.next(false);
    this.errorSubject.next(null);
  }

  private appendEvents(turn: number, events: string[]): void {
    if (!events || events.length === 0) {
      return;
    }
    const newEntries: EventLogEntry[] = events.map((message) => ({ turn, message }));
    // Prepend newest turn events so the top of the panel always shows the latest action.
    this.eventLogSubject.next([...newEntries.reverse(), ...this.eventLogSubject.value]);
  }

  private handleError(err: unknown): void {
    const message =
      (err as { error?: { message?: string }; message?: string })?.error?.message ??
      (err as { message?: string })?.message ??
      'Unexpected server error';
    this.errorSubject.next(message);
  }
}
