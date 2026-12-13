Where things go
----------------
client/public/assets/audio/music/   -> put secrets-the-old-library.mp3 here
client/public/assets/audio/sfx/     -> walk.mp3, gem.mp3, well-lose.mp3, win.mp3, loophole.mp3
client/public/assets/ui/icons/      -> sound.webp, mute.webp (placeholder icons, replace if you have better ones)
client/src/app/services/audio.service.ts         -> new file
client/src/app/components/sound-settings/        -> new component (3 files)
client/src/app/components/event-log/event-log.ts -> REPLACES the existing file (adds sound triggers)
client/src/app/app.ts / app.html / app.css        -> REPLACE the existing files (adds the sound button + music on/off)

Rename your uploaded files to match the service:
  collecting-gems.mp3        -> gem.mp3
  walk-move.mp3               -> walk.mp3
  well-lose.mp3                (already matches)
  Win.mp3                     -> win.mp3
  loop-hole-enter.mp3         -> loophole.mp3
  Secrets-the-old-libr....mp3 -> secrets-the-old-library.mp3

Not wired up yet (no matching sound effect was uploaded):
  - LIFE_LOST caused by an enemy (only the well sound plays for LIFE_LOST right now)
  - GAME_ENDED: LOST (no "lose" / game-over jingle yet, only "win" plays)
Add a clip and one line in event-log.ts's playSoundFor() when you have them.
