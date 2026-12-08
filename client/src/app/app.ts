import { Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { GameApiService } from './services/game-api.service';
import { GameStateDto } from './models/game-state-dto.model';
import { MazeBoard } from './components/maze-board/maze-board';

@Component({
  imports: [RouterOutlet, MazeBoard],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('client');
  private gameApiService = inject(GameApiService);

  game?: GameStateDto;

  startGame() {
    this.gameApiService.createGame('Player', 'maze-1', 'EASY').subscribe({
      next: (game) => {
        this.game = game;
        console.log('Game created:', game);
      },
      error: (error) => {
        console.error('Failed to start game:', error);
      }
    });
  }
}
