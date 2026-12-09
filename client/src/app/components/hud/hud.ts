import { Component, inject, input, OnInit } from '@angular/core';
import { AsyncPipe, DecimalPipe } from '@angular/common';
import { GameStoreService } from '../../services/game-store.service';

@Component({
  imports: [AsyncPipe, DecimalPipe],
  selector: 'app-hud',
  standalone: true,
  styleUrl: './hud.css',
  templateUrl: './hud.html',
})
export class Hud implements OnInit {
  readonly gameId = input.required<string>();

  private readonly store = inject(GameStoreService);
  readonly hud$ = this.store.hud$;

  ngOnInit(): void {
    this.store.refreshHud(this.gameId());
  }
}
