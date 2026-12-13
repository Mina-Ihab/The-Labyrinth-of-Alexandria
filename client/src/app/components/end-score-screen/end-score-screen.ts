import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { map } from 'rxjs';
import { GameStoreService } from '../../services/game-store.service';

@Component({
  selector: 'app-end-score-screen',
  standalone: true,
  imports: [AsyncPipe],
  templateUrl: './end-score-screen.html',
  styleUrl: './end-score-screen.css',
})
export class EndScoreScreen {
  private readonly store = inject(GameStoreService);

  readonly gameState$ = this.store.gameState$;
  readonly hud$ = this.store.hud$;
  readonly loading$ = this.store.loading$;
  readonly playerName$ = this.store.playerName$;

  readonly isWon$ = this.store.gameState$.pipe(
    map((state) => state?.status === 'WON')
  );

  readonly formattedTime$ = this.store.gameState$.pipe(
    map((state) => {
      const totalSeconds = state?.elapsedSeconds ?? 0;
      const mins = Math.floor(totalSeconds / 60);
      const secs = totalSeconds % 60;
      return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')} (${totalSeconds}s)`;
    })
  );

  restart(): void {
    this.store.restartGame();
  }

  newGame(): void {
    this.store.resetStore();
  }
}