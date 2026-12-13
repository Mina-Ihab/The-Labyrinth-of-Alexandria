import { Component, computed, DestroyRef, HostListener, inject, input, OnInit, signal } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GameApiService } from '../../services/game-api.service';
import { AudioService } from '../../services/audio.service';
import { MazeDto } from '../../models/maze-dto.model';
import { GameStateDto } from '../../models/game-state-dto.model';
import { Direction } from '../../models/direction.model';
import { Hud } from '../hud/hud';
import { GameStoreService } from '../../services/game-store.service';
import { buildTiles, enemyKind, gemKind, isCellDiscovered } from './maze-theme';
import { debounceTime, filter } from 'rxjs';
import { Maze3d } from '../maze-3d/maze-3d';
import { CAMERA_STRATEGIES } from '../maze-3d/camera-strategies';

@Component({
  imports: [AsyncPipe, Hud, Maze3d],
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
  private readonly audio = inject(AudioService);
  private readonly destroyRef = inject(DestroyRef);

  // Signals ensure zoneless change detection updates the board whenever data arrives
  readonly maze = signal<MazeDto | undefined>(undefined);
  readonly game = signal<GameStateDto | undefined>(undefined);
  readonly error$ = this.store.error$;

  // Picture choices for every cell, computed once when the maze arrives (display only).
  readonly tiles = computed(() => {
    const maze = this.maze();
    return maze ? buildTiles(maze) : [];
  });

  // Which way the hero sprite looks, and whether his walk animation is playing (display only).
  private readonly facing = signal<'front' | 'back' | 'right' | 'left'>('front');
  private readonly walking = signal(false);
  private walkTimer?: ReturnType<typeof setTimeout>;

  /** CSS classes of the hero sprite: direction, mirrored when going left, walking while moving. */
  readonly heroClass = computed(() => {
    const dir = this.facing();
    const sheet = dir === 'left' ? 'right' : dir;
    return `hero-${sheet}` + (dir === 'left' ? ' flip' : '') + (this.walking() ? ' walking' : '');
  });

  /** 2D or 3D view, and which camera strategy is active (display only). */
  readonly viewMode = signal<'2d' | '3d'>('2d');
  readonly cameraMode = signal('third');
  readonly cameraLabel = computed(() => CAMERA_STRATEGIES.get(this.cameraMode())?.label ?? '');
  /** The way the hero looks in 3D. View state only, the server never sees it. */
  readonly facingDir = signal<Direction>('DOWN');

  toggleView(): void {
    this.viewMode.update((v) => (v === '2d' ? '3d' : '2d'));
  }

  cycleCamera(): void {
    const keys = [...CAMERA_STRATEGIES.keys()];
    const next = keys[(keys.indexOf(this.cameraMode()) + 1) % keys.length];
    this.cameraMode.set(next);
  }

  /** Which dialog is open over the board, or null. */
  readonly dialog = signal<'restart' | 'exit' | 'menu' | null>(null);
  readonly savedNotice = signal(false);

  saveGame(): void {
    this.store.saveCurrentGame();
    this.savedNotice.set(true);
    setTimeout(() => this.savedNotice.set(false), 1800);
  }

  /** Asks first while a game is running, so nobody loses it by mistake. */
  ask(action: 'restart' | 'exit'): void {
    if (this.game()?.status === 'PLAYING') {
      this.dialog.set(action);
    } else {
      this.confirm(action);
    }
  }

  confirm(action: 'restart' | 'exit'): void {
    this.dialog.set(null);
    if (action === 'restart') this.restartGame();
    else this.exitGame();
  }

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
    this.store.error$
      .pipe(
        debounceTime(2500),
        filter((message) => !!message && !!this.maze()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => this.store.clearError());
    this.destroyRef.onDestroy(() => clearTimeout(this.walkTimer));

    this.store.gameState$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((state) => {
        if (state && state.gameId === this.gameId()) {
          this.trackHeroMove(this.game(), state);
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
   * Turns the hero sprite towards the cell he just stepped to and plays his walk animation
   * and footstep sound. A jump of more than one cell (loophole, or sent back to the entrance)
   * is ignored — that case already has its own sound effect from the store's event log.
   * This only changes the picture/sound, the server alone decides where the hero is.
   * @param before the previous game state, if any.
   * @param after the state that just arrived.
   */
  private trackHeroMove(before: GameStateDto | undefined, after: GameStateDto): void {
    if (!before) {
      return;
    }
    const dx = after.hero.x - before.hero.x;
    const dy = after.hero.y - before.hero.y;
    if (Math.abs(dx) + Math.abs(dy) !== 1) {
      return;
    }

    if (dx === 1) this.facing.set('right');
    else if (dx === -1) this.facing.set('left');
    else if (dy === -1) this.facing.set('back'); // going up the screen: we see his back
    else this.facing.set('front');

    this.walking.set(true);
    clearTimeout(this.walkTimer);
    this.walkTimer = setTimeout(() => this.walking.set(false), 350);

    this.audio.playSfx('walk');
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
    return isCellDiscovered(this.game(), x, y);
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
   * Sprite name of the enemy standing on this position.
   * @param x the column in the grid.
   * @param y the row in the grid.
   * @returns 'mummy', 'scarab', 'spirit' or 'guardian', or null when no enemy is here.
   */
  enemyKindAt(x: number, y: number): string | null {
    const game = this.game();
    if (!game || !this.isDiscovered(x, y)
      || !game.enemies.some((enemy) => enemy.x === x && enemy.y === y)) {
      return null;
    }
    return enemyKind(game.level);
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
   * Colour of the gem lying on this position.
   * @param x the column in the grid.
   * @param y the row in the grid.
   */
  gemKindAt(x: number, y: number): string {
    return gemKind(x, y);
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

  private static readonly RIGHT_OF: Record<Direction, Direction> = {
    DOWN: 'LEFT',
    LEFT: 'UP',
    UP: 'RIGHT',
    RIGHT: 'DOWN',
  };
  private static readonly OPPOSITE: Record<Direction, Direction> = {
    UP: 'DOWN',
    DOWN: 'UP',
    LEFT: 'RIGHT',
    RIGHT: 'LEFT',
  };

  /**
   * Turns the pressed key into the absolute direction the API expects.
   * In 3D (any camera): Up = forward, Down = backward, Left/Right = turn in place
   * (a turn only changes the view, so nothing is sent and no turn is consumed).
   * In 2D the keys are absolute, as before.
   * @param pressed the direction key the player pressed.
   * @returns the direction to send, or null if the key only turned the camera.
   */
  private resolveDirection(pressed: Direction): Direction | null {
    const relative = this.viewMode() === '3d';
    if (!relative) {
      this.facingDir.set(pressed);
      return pressed;
    }
    const f = this.facingDir();
    switch (pressed) {
      case 'UP':
        return f;
      case 'DOWN':
        return MazeBoard.OPPOSITE[f];
      case 'RIGHT':
        this.facingDir.set(MazeBoard.RIGHT_OF[f]);
        return null;
      case 'LEFT':
        this.facingDir.set(MazeBoard.OPPOSITE[MazeBoard.RIGHT_OF[f]]);
        return null;
    }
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
    if (event.key === 'Escape' && this.game()?.status === 'PLAYING') {
      this.dialog.set(this.dialog() ? null : 'menu');
      return;
    }
    if (this.dialog()) return; // the hero does not move behind a dialog

    let direction: Direction | undefined;

    // event.code is the physical key, so WASD and V work on any keyboard language (Arabic too).
    switch (event.code) {
      case 'ArrowUp':
      case 'KeyW':
        direction = 'UP';
        break;

      case 'ArrowDown':
      case 'KeyS':
        direction = 'DOWN';
        break;

      case 'ArrowLeft':
      case 'KeyA':
        direction = 'LEFT';
        break;

      case 'ArrowRight':
      case 'KeyD':
        direction = 'RIGHT';
        break;
    }

    // B switches between the 2D board and the 3D view, from either one
    if (event.code === 'KeyB') {
      this.toggleView();
      return;
    }

    if (event.code === 'KeyV' && this.viewMode() === '3d') {
      this.cycleCamera();
      return;
    }

    if (direction) {
      event.preventDefault();
      const resolved = this.resolveDirection(direction);
      if (resolved) this.moveHero(resolved);
    }
  }
}
