import { Injectable } from '@angular/core';

/** Names of the short sound effects, matching files under public/assets/audio/sfx/. */
export type SfxName = 'walk' | 'gem' | 'well-lose' | 'win' | 'loophole' | 'damage';

const SFX_FILES: Record<SfxName, string> = {
  walk: 'walk.mp3',
  gem: 'gem.mp3',
  'well-lose': 'well-lose.mp3',
  win: 'win.mp3',
  loophole: 'loophole.mp3',
  damage: 'damage.mp3',
};

const MUSIC_FILE = 'secrets-the-old-library.mp3';
const AUDIO_BASE = '/assets/audio/';

const STORAGE_KEY = 'labyrinth.audio.v1';

interface StoredVolumes {
  music: number;
  sfx: number;
  muted: boolean;
}

/**
 * Plays the background music and short sound effects. Display only: nothing here
 * decides a game rule, it only reacts to events the rest of the app tells it about.
 *
 * Volumes are remembered in localStorage, so a player's chosen levels survive a reload.
 */
@Injectable({ providedIn: 'root' })
export class AudioService {
  private music = new Audio(AUDIO_BASE + 'music/' + MUSIC_FILE);
  private sfxPool = new Map<SfxName, HTMLAudioElement[]>();

  private musicVolume = 0.5;
  private sfxVolume = 0.7;
  private muted = false;

  /** True once playMusic() has been asked to start, even if the browser is still blocking it. */
  private musicRequested = false;

  constructor() {
    this.music.loop = true;
    this.restoreVolumes();
    this.applyMusicVolume();

    // Browsers block audio before the user interacts with the page at all. If that happens,
    // retry once on the first click/key/touch anywhere, so music still starts on its own.
    const retry = () => {
      if (this.musicRequested && this.music.paused) {
        this.music.play().catch(() => {});
      }
      window.removeEventListener('pointerdown', retry);
      window.removeEventListener('keydown', retry);
    };
    window.addEventListener('pointerdown', retry);
    window.addEventListener('keydown', retry);
  }

  /** Starts the background music (does nothing if it is already playing). */
  playMusic(): void {
    this.musicRequested = true;
    if (this.music.paused) {
      this.music.play().catch(() => {
        // Autoplay was blocked; the pointerdown/keydown retry above will start it shortly.
      });
    }
  }

  /** Stops the background music (used when leaving to the main menu). */
  stopMusic(): void {
    this.musicRequested = false;
    this.music.pause();
    this.music.currentTime = 0;
  }

  /**
   * Plays one short sound effect. A few overlapping copies of the same clip are kept
   * ready, so rapid moves do not cut a still-playing sound short.
   * @param name which effect to play.
   */
  playSfx(name: SfxName): void {
    if (this.muted) {
      return;
    }
    const pool = this.sfxPool.get(name) ?? this.buildPool(name);
    const clip = pool.find((a) => a.paused) ?? pool[0];
    clip.volume = this.sfxVolume;
    clip.currentTime = 0;
    clip.play().catch(() => {});
  }

  private buildPool(name: SfxName): HTMLAudioElement[] {
    const pool = Array.from({ length: 3 }, () => new Audio(AUDIO_BASE + 'sfx/' + SFX_FILES[name]));
    this.sfxPool.set(name, pool);
    return pool;
  }

  /** @returns the current music volume, 0 to 1. */
  getMusicVolume(): number {
    return this.musicVolume;
  }

  /** @returns the current sound-effect volume, 0 to 1. */
  getSfxVolume(): number {
    return this.sfxVolume;
  }

  /** @returns whether sound is currently muted. */
  isMuted(): boolean {
    return this.muted;
  }

  /** @param volume 0 (silent) to 1 (full). */
  setMusicVolume(volume: number): void {
    this.musicVolume = clamp01(volume);
    this.applyMusicVolume();
    this.persist();
  }

  /** @param volume 0 (silent) to 1 (full). Applies to the next sound effects played. */
  setSfxVolume(volume: number): void {
    this.sfxVolume = clamp01(volume);
    this.persist();
  }

  /** Mutes or unmutes both music and effects, keeping the chosen volume levels. */
  setMuted(muted: boolean): void {
    this.muted = muted;
    this.applyMusicVolume();
    this.persist();
  }

  private applyMusicVolume(): void {
    this.music.volume = this.muted ? 0 : this.musicVolume;
  }

  private restoreVolumes(): void {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return;
      }
      const saved = JSON.parse(raw) as Partial<StoredVolumes>;
      if (typeof saved.music === 'number') this.musicVolume = clamp01(saved.music);
      if (typeof saved.sfx === 'number') this.sfxVolume = clamp01(saved.sfx);
      if (typeof saved.muted === 'boolean') this.muted = saved.muted;
    } catch {
      // Corrupt or inaccessible storage: keep the defaults.
    }
  }

  private persist(): void {
    try {
      const data: StoredVolumes = { music: this.musicVolume, sfx: this.sfxVolume, muted: this.muted };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
    } catch {
      // Storage not available (e.g. private browsing): volumes just won't survive a reload.
    }
  }
}

function clamp01(n: number): number {
  return Math.min(1, Math.max(0, n));
}