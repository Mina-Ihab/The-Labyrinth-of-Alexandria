import { Component, DestroyRef, HostListener, inject, input, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GameApiService } from '../../services/game-api.service';
import { MazeDto } from '../../models/maze-dto.model';
import { GameStateDto } from '../../models/game-state-dto.model';
import { Direction } from '../../models/direction.model';
import { Hud } from '../hud/hud';
import { GameStoreService } from '../../services/game-store.service';

@Component({
  imports: [Hud],
  selector: 'app-maze-board',
  styleUrl: './maze-board.css',
  templateUrl: './maze-board.html',
})
export class MazeBoard implements OnInit {
  // Parent must send this variables
  mazeId = input.required<string>();
  gameId = input.required<string>();

  // Inject api service dependency
  gameApiService = inject(GameApiService);
  private readonly store = inject(GameStoreService);
  private readonly destroyRef = inject(DestroyRef);
  // Optional MazeDto
  maze?: MazeDto;
  game?: GameStateDto;

  // The initialization
  ngOnInit() {
    this.store.gameState$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((state) => {
        if (state && state.gameId === this.gameId()) {
          this.game = state;
        }
      });

    // '.subscribe' to listen to the result of the request
    this.gameApiService.getMaze(this.mazeId()).subscribe({
      // request succeeded
      next: (maze) => {
        this.maze = maze;
      },
      // request failed
      error: (error) => {
        console.error('Failed to load maze:', error);
      },
    });

    this.gameApiService.getGame(this.gameId()).subscribe({
      next: (game) => {
        this.game = game;
      },
      error: (error) => {
        console.error('Failed to load game:', error);
      },
    });
  }

  /**
   * Check if this position is a hero position.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isHero(x: number, y: number): boolean {
    return this.game?.hero.x === x && this.game?.hero.y === y;
  }

  /**
   * Check if this position contains an enemy.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isEnemy(x: number, y: number): boolean {
    return this.game?.enemies.some((enemy) => enemy.x === x && enemy.y === y) ?? false;
  }

  /**
   * Check if this position contains a gem.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  isGem(x: number, y: number): boolean {
    return this.game?.gemsOnBoard.some((gem) => gem.x === x && gem.y === y) ?? false;
  }

  /**
   * Sends a movement request and updates the game state.
   * @param direction the direction in which the hero should move.
   */
  moveHero(direction: Direction): void {
    if (!this.game || this.game.status !== 'PLAYING') {
      return;
    }

    this.store.move(direction);
  }

  /**
   * Handles keyboard input to move the hero.
   * @param event the keyboard event.
   */
  @HostListener('window:keydown', [`$event`])
  handleKeyboardEvent(event: KeyboardEvent): void {
    let direction: Direction | undefined;

    switch (event.key) {
      case 'ArrowUp':
        direction = 'UP';
        break;

      case 'ArrowDown':
        direction = 'DOWN';
        break;

      case 'ArrowLeft':
        direction = 'LEFT';
        break;

      case 'ArrowRight':
        direction = 'RIGHT';
        break;

      case 'w':
      case 'W':
        direction = 'UP';
        break;

      case 's':
      case 'S':
        direction = 'DOWN';
        break;

      case 'a':
      case 'A':
        direction = 'LEFT';
        break;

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
