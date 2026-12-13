import { Component, inject, input, OnInit } from '@angular/core';
import { AsyncPipe, DecimalPipe } from '@angular/common';
import { GameStoreService } from '../../services/game-store.service';
import { Direction } from '../../models/direction.model';

/** Clockwise angle on the 2D board of each direction, with UP = 0. */
const FACING_ANGLE: Record<Direction, number> = { UP: 0, RIGHT: 90, DOWN: 180, LEFT: 270 };

@Component({
  imports: [AsyncPipe, DecimalPipe],
  selector: 'app-hud',
  standalone: true,
  styleUrl: './hud.css',
  templateUrl: './hud.html',
})
export class Hud implements OnInit {
  readonly gameId = input.required<string>();

  /**
   * The way the camera looks in the 3D view, or null on the 2D board.
   * Display only: it just turns the compass picture, the exit direction itself comes from the server.
   */
  readonly facing = input<Direction | null>(null);

  private readonly store = inject(GameStoreService);
  readonly hud$ = this.store.hud$;

  /** Last angle given to the picture, so the compass turns the short way round (never a full spin). */
  private lastAngle = 0;

  ngOnInit(): void {
    this.store.refreshHud(this.gameId());
  }

  /**
   * Angle at which the compass arrow is drawn.
   * On the 2D board the screen is the map, so it is the server's bearing unchanged.
   * In 3D the screen's "up" is the direction the camera looks, so that direction is subtracted:
   * an exit straight ahead of the camera always points the arrow up.
   * @param bearing degrees clockwise from the hero to the nearest exit (from the server).
   * @returns the rotation in degrees to apply to the compass picture.
   */
  compassAngle(bearing: number): number {
    const facing = this.facing();
    if (facing === null) {
      this.lastAngle = bearing;
      return bearing;
    }
    const target = bearing - FACING_ANGLE[facing];
    const delta = ((((target - this.lastAngle) % 360) + 540) % 360) - 180;
    this.lastAngle += delta;
    return this.lastAngle;
  }
}