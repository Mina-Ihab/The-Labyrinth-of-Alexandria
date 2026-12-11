import { Component, DestroyRef, HostListener, inject, input, OnInit, signal } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GameApiService } from '../../services/game-api.service';
import { MazeDto } from '../../models/maze-dto.model';
import { GameStateDto } from '../../models/game-state-dto.model';
import { Direction } from '../../models/direction.model';
import { Hud } from '../hud/hud';
import { GameStoreService } from '../../services/game-store.service';

@Component({
  imports: [AsyncPipe, Hud],
  selector: 'app-maze-board',
  styleUrl: './maze-board.css',
  templateUrl: './maze-board.html',
})
export class MazeBoard implements OnInit {
  // Parent must send these inputs
  mazeId = input.required<string>();
  gameId = input.required<string>();

  // Inject API service and centralized store
  gameApiService = inject(GameApiService);
  private readonly store = inject(GameStoreService);
  private readonly destroyRef = inject(DestroyRef);

  // Signals ensure zoneless change detection updates the board whenever data arrives
  readonly maze = signal<MazeDto | undefined>(undefined);
  readonly game = signal<GameStateDto | undefined>(undefined);
  readonly error$ = this.store.error$;

  clearError(): void {
    this.store.clearError();
  }

  restartGame(): void {
    this.store.restartGame();
  }

  exitGame(): void {
    this.store.resetStore();
  }

  // Initialization
  ngOnInit() {
    this.store.gameState$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((state) => {
        if (state && state.gameId === this.gameId()) {
          this.game.set(state);
        }
      });

    this.gameApiService.getMaze(this.mazeId()).subscribe({
      next: (maze) => {
        this.maze.set(maze);
      },
      error: (error) => {
        this.store.reportError(error);
      },
    });

    if (!this.game()) {
      this.gameApiService.getGame(this.gameId()).subscribe({
        next: (game) => {
          // Only apply the initial fetch if no newer state arrived via gameState$ while in flight.
          if (!this.game()) {
            this.game.set(game);
          }
        },
        error: (error) => {
          this.store.reportError(error);
        },
      });
    }
  }

  /**
   * Check if this position is the hero's position.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isHero(x: number, y: number): boolean {
    const current = this.game();
    return this.isDiscovered(x, y) && current?.hero.x === x && current?.hero.y === y;
  }

  /**
   * Reads the server-computed discovery state for one cell.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isDiscovered(x: number, y: number): boolean {
    const current = this.game();
    return current !== undefined
      && (!current.fogOfWar || current.revealedCells[y]?.[x] === true);
  }

  /**
   * Check if this position contains an enemy.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isEnemy(x: number, y: number): boolean {
    return this.isDiscovered(x, y)
      && (this.game()?.enemies.some((enemy) => enemy.x === x && enemy.y === y) ?? false);
  }

  /**
   * Check if this position contains a gem.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isGem(x: number, y: number): boolean {
    return this.isDiscovered(x, y)
      && (this.game()?.gemsOnBoard.some((gem) => gem.x === x && gem.y === y) ?? false);
  }

  /**
   * Dispatches a movement request through the centralized GameStoreService
   * so the board, HUD, event log, and end-game screen all stay in sync.
   * @param direction the direction in which the hero should move.
   */
  moveHero(direction: Direction): void {
    const current = this.game();
    if (!current || current.status !== 'PLAYING') {
      return;
    }

    this.store.move(direction);
  }

  /**
   * Handles keyboard input to move the hero.
   * @param event the keyboard event.
   */
  @HostListener('window:keydown', ['$event'])
  handleKeyboardEvent(event: KeyboardEvent): void {
    // Never intercept browser/OS shortcuts like Ctrl+S, Cmd+A, or Alt+Arrow.
    if (event.ctrlKey || event.metaKey || event.altKey) {
      return;
    }

    let direction: Direction | undefined;

    switch (event.key) {
      case 'ArrowUp':
      case 'w':
      case 'W':
        direction = 'UP';
        break;

      case 'ArrowDown':
      case 's':
      case 'S':
        direction = 'DOWN';
        break;

      case 'ArrowLeft':
      case 'a':
      case 'A':
        direction = 'LEFT';
        break;

      case 'ArrowRight':
      case 'd':
      case 'D':
        direction = 'RIGHT';
        break;
    }

    if (direction) {
      event.preventDefault();
      this.moveHero(direction);
    }
  }
}
