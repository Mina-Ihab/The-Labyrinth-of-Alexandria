import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { GameStoreService } from '../../services/game-store.service';

/**
 * Displays the chronological stream of server-emitted domain events
 * (hero moves, life losses, gem spawns/collections, loophole teleports, game end).
 */
@Component({
  selector: 'app-event-log',
  standalone: true,
  imports: [AsyncPipe],
  templateUrl: './event-log.html',
  styleUrl: './event-log.css',
})
export class EventLogComponent {
  private readonly store = inject(GameStoreService);

  /** Observable list of event log entries from the centralized game store. */
  readonly events$ = this.store.eventLog$;

  /**
   * Maps an event message prefix to a CSS badge class for quick visual scanning.
   *
   * @param message formatted event string from the server.
   */
  badgeClass(message: string): string {
    if (message.startsWith('LIFE_LOST')) return 'badge-danger';
    if (message.startsWith('GEM_COLLECTED') || message.startsWith('GEM_SPAWNED')) return 'badge-gem';
    if (message.startsWith('TELEPORTED')) return 'badge-portal';
    if (message.startsWith('GAME_ENDED')) return 'badge-end';
    return 'badge-move';
  }
}
