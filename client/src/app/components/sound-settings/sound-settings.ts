import { Component, inject, signal } from '@angular/core';
import { AudioService } from '../../services/audio.service';

/**
 * The ⚙ sound button and the small panel it opens. Shared by the title screen
 * and the in-game bar, so the player sets volumes once and it applies everywhere
 * (AudioService itself remembers the levels between sessions).
 */
@Component({
  selector: 'app-sound-settings',
  templateUrl: './sound-settings.html',
  styleUrl: './sound-settings.css',
})
export class SoundSettings {
  private readonly audio = inject(AudioService);

  open = signal(false);

  musicVolume = signal(this.audio.getMusicVolume());
  sfxVolume = signal(this.audio.getSfxVolume());
  muted = signal(this.audio.isMuted());

  toggle(): void {
    this.open.update((v) => !v);
  }

  close(): void {
    this.open.set(false);
  }

  onMusicInput(value: string): void {
    const v = Number(value) / 100;
    this.musicVolume.set(v);
    this.audio.setMusicVolume(v);
  }

  onSfxInput(value: string): void {
    const v = Number(value) / 100;
    this.sfxVolume.set(v);
    this.audio.setSfxVolume(v);
    this.audio.playSfx('gem'); // lets the player hear the level they just picked
  }

  toggleMute(): void {
    const next = !this.muted();
    this.muted.set(next);
    this.audio.setMuted(next);
  }
}
