import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { GameStateDto } from './models/game-state-dto.model';
import { MazeBoard } from './components/maze-board/maze-board';
import { StartGameForm } from './components/start-game-form/start-game-form';

@Component({
  imports: [RouterOutlet, MazeBoard, StartGameForm],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('client');

  game?: GameStateDto;
}