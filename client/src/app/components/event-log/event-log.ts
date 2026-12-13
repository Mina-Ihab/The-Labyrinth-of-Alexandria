import { Component, inject } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { GameStoreService } from '../../services/game-store.service';
import { AudioService } from '../../services/audio.service';

/** Icon + short text shown for one event line. */
interface EventView {
  icon: string;
  text: string;
}

/**
 * Displays the chronological stream of server-emitted domain events
 * (hero moves, life losses, gem spawns/collections, loophole teleports, game end).
 *
 * It is also where sounds are triggered: this component already sees every new
 * event message as it arrives, so it asks AudioService to play the matching clip.
 * This is display-only — it never decides a game rule, only reacts to what the
 * server already reported.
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
  private readonly audio = inject(AudioService);

  /** Observable list of event log entries from the centralized game store. */
  readonly events$ = this.store.eventLog$;

  // How many entries we've already reacted to, so a sound plays once per event,
  // not again every time the log re-renders.
  private seenCount = 0;

  constructor() {
    this.events$.subscribe((entries) => {
      // A fresh game (or a restart) resets the log to a shorter list; track from there
      // instead of replaying every past sound at once.
      if (entries.length < this.seenCount) {
        this.seenCount = 0;
      }
      for (let i = this.seenCount; i < entries.length; i++) {
        this.playSoundFor(entries[i].message);
      }
      this.seenCount = entries.length;
    });
  }

  /**
   * Maps an event message prefix to a CSS badge class for quick visual scanning.
   * @param message formatted event string from the server.
   */
  badgeClass(message: string): string {
    if (message.startsWith('LIFE_LOST')) return 'badge-danger';
    if (message.startsWith('GEM_COLLECTED') || message.startsWith('GEM_SPAWNED')) return 'badge-gem';
    if (message.startsWith('TELEPORTED')) return 'badge-portal';
    if (message.startsWith('GAME_ENDED')) return 'badge-end';
    return 'badge-move';
  }

  /**
   * Turns one raw server event message into an icon + short readable line.
   * @param message formatted event string, e.g. "HERO_MOVED: (3, 5)".
   * @returns the icon and text to show, or null to hide this event from the log.
   */
  view(message: string): EventView | null {
    if (message.startsWith('HERO_MOVED')) {
      return { icon: '🧍', text: 'You moved' };
    }
    if (message.startsWith('ENEMY_MOVED')) {
      return { icon: '👹', text: 'A guardian moved' };
    }
    if (message.startsWith('LIFE_LOST')) {
      const cause = message.includes('WELL') ? 'a well' : 'a guardian';
      return { icon: '💔', text: `Lost a life to ${cause}` };
    }
    if (message.startsWith('GEM_COLLECTED')) {
      return { icon: '💎', text: 'Gem collected' };
    }
    if (message.startsWith('GEM_SPAWNED')) {
      return { icon: '✨', text: 'A gem appeared' };
    }
    if (message.startsWith('TELEPORTED')) {
      return { icon: '🌀', text: 'Teleported through a loophole' };
    }
    if (message.startsWith('GAME_ENDED')) {
      const won = message.includes('WON');
      return { icon: won ? '🏆' : '💀', text: won ? 'You escaped!' : 'The labyrinth claimed you' };
    }
    return null;
  }

  /**
   * Plays the sound effect, if any, that matches one server event message.
   * @param message formatted event string, e.g. "HERO_MOVED: (3, 5)" or "GAME_ENDED: WON".
   */
  private playSoundFor(message: string): void {
    if (message.startsWith('HERO_MOVED')) {
      this.audio.playSfx('walk');
    } else if (message.startsWith('GEM_COLLECTED')) {
      this.audio.playSfx('gem');
    } else if (message.startsWith('TELEPORTED')) {
      this.audio.playSfx('loophole');
    } else if (message.startsWith('LIFE_LOST: WELL')) {
      this.audio.playSfx('well-lose');
    } else if (message.startsWith('GAME_ENDED: WON')) {
      this.audio.playSfx('win');
    }
    // LIFE_LOST: ENEMY and GAME_ENDED: LOST have no clip yet.
  }
}