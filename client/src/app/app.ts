import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { GameStoreService } from './services/game-store.service';
import { MazeBoard } from './components/maze-board/maze-board';
import { StartGameForm } from './components/start-game-form/start-game-form';
import { EndScoreScreen } from './components/end-score-screen/end-score-screen';
import { EventLogComponent } from './components/event-log/event-log';
import { GameStateDto } from './models/game-state-dto.model';

@Component({
  imports: [MazeBoard, StartGameForm, EndScoreScreen, EventLogComponent],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('client');
  private readonly store = inject(GameStoreService);

  readonly gameState = toSignal(this.store.gameState$, { initialValue: null });
  readonly isFinished = computed(() => {
    const status = this.gameState()?.status;
    return status === 'WON' || status === 'LOST';
  });

  onGameStarted(state: GameStateDto): void {
    this.store.adoptGame(state);
  }
}