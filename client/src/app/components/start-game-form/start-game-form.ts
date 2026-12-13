import { Component, computed, inject, OnInit, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GameApiService } from '../../services/game-api.service';
import { ApiError } from '../../interceptors/error-interceptor';
import { MazeInfoDto } from '../../models/maze-info-dto.model';
import { Level } from '../../models/level.model';
import { GameStateDto } from '../../models/game-state-dto.model';

@Component({
  imports: [FormsModule],
  selector: 'app-start-game-form',
  styleUrl: './start-game-form.css',
  templateUrl: './start-game-form.html',
})
export class StartGameForm implements OnInit {
  // sent to the parent once the server has created the game
  gameStarted = output<GameStateDto>();

  private gameApiService = inject(GameApiService);

  // lists loaded from the server
  mazes = signal<MazeInfoDto[]>([]);
  levels = signal<Level[]>([]);

  // form values
  playerName = signal('');
  mazeId = signal('');
  level = signal('');
  seed = signal<number | null>(null);

  loading = signal(false);
  errorMessage = signal('');

  // the "how to play" window is open, and which page of it is shown
  help = signal(false);
  helpPage = signal<'2d' | '3d'>('2d');

  /** Opens the "how to play" window on its first page (the 2D controls). */
  openHelp(): void {
    this.helpPage.set('2d');
    this.help.set(true);
  }

  /** Switches the "how to play" window between the 2D controls and the 3D controls. */
  toggleHelpPage(): void {
    this.helpPage.update((p) => (p === '2d' ? '3d' : '2d'));
  }

  canStart = computed(
    () =>
      this.playerName().trim() !== '' &&
      this.mazeId() !== '' &&
      this.level() !== '' &&
      !this.loading(),
  );

  ngOnInit() {
    this.gameApiService.listMazes().subscribe({
      next: (mazes) => {
        this.mazes.set(mazes);
        // select the first maze by default
        if (mazes.length > 0) {
          this.mazeId.set(mazes[0].id);
        }
      },
      error: (error: ApiError) => this.errorMessage.set(error.message),
    });

    this.gameApiService.getLevels().subscribe({
      next: (levels) => {
        this.levels.set(levels);
        if (levels.length > 0) {
          this.level.set(levels[0]);
        }
      },
      error: (error: ApiError) => this.errorMessage.set(error.message),
    });
  }

  /**
   * Selects the next maze (+1) or the previous one (-1) in the list,
   * going around at both ends, so any number of mazes fits in one small control.
   * @param delta +1 for the next maze, -1 for the previous one.
   */
  stepMaze(delta: number): void {
    const list = this.mazes();
    if (list.length === 0) {
      return;
    }
    const current = list.findIndex((m) => m.id === this.mazeId());
    const next = (current + delta + list.length) % list.length;
    this.mazeId.set(list[next].id);
  }

  /**
   * Sends the start request, then tells the parent about the new game.
   * On failure the server's message is shown under the form.
   */
  start(): void {
    if (!this.canStart()) {
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    // an empty seed field means "let the server choose"
    const seed = this.seed() ?? undefined;

    this.gameApiService
      .createGame(this.playerName().trim(), this.mazeId(), this.level(), seed)
      .subscribe({
        next: (game) => {
          this.loading.set(false);
          this.gameStarted.emit(game);
        },
        error: (error: ApiError) => {
          this.loading.set(false);
          this.errorMessage.set(error.message);
        },
      });
  }
}