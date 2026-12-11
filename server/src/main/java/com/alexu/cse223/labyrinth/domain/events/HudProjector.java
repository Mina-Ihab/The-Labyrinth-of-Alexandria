package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Hero;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.LifeLossCause;

public class HudProjector implements GameEventObserver {
    private Position heroPosition;
    private int remainingLives;
    private int totalGemsCollected;
    private GameStatus gameStatus;
    private LifeLossCause lifeLossCause;

    public HudProjector(Position heroPosition, int remainingLives, int totalGemsCollected,
                        GameStatus gameStatus, LifeLossCause lifeLossCause) {

        if (heroPosition == null) {
            throw new IllegalArgumentException("Hero position cannot be null.");
        }

        if (remainingLives < 0 || remainingLives > Hero.MAX_LIVES) {
            throw new IllegalArgumentException("Invalid number of remaining lives.");
        }

        if (totalGemsCollected < 0) {
            throw new IllegalArgumentException("Total gems collected cannot be negative.");
        }

        if (gameStatus == null) {
            throw new IllegalArgumentException("Game status cannot be null.");
        }

        this.heroPosition = heroPosition;
        this.remainingLives = remainingLives;
        this.totalGemsCollected = totalGemsCollected;
        this.gameStatus = gameStatus;
        this.lifeLossCause = lifeLossCause;
    }

    /**
     * Handles a game event received by the observer.
     * @param event the game event received by the observer.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event instanceof HeroMoved heroMoved) {
            this.heroPosition = heroMoved.newPosition();
        } else if (event instanceof LifeLost(LifeLossCause lossCause, int lives)) {
            this.remainingLives = lives;
            this.lifeLossCause = lossCause;
        } else if (event instanceof GemCollected(int totalGemCollected)) {
            this.totalGemsCollected = totalGemCollected;
            if (this.remainingLives < Hero.MAX_LIVES) {
                this.remainingLives++;
            }
        } else if (event instanceof GameEnded(GameStatus status)) {
            this.gameStatus = status;
        } else if (event instanceof TeleportedThroughLoophole teleportedThroughLoophole) {
            this.heroPosition = teleportedThroughLoophole.toPosition();
        }
    }

    /**
     * @return the current hero position.
     */
    public Position getHeroPosition() {
        return heroPosition;
    }

    /**
     * @return the remaining lives.
     */
    public int getRemainingLives() {
        return remainingLives;
    }

    /**
     * @return the total gems collected.
     */
    public int getTotalGemsCollected() {
        return totalGemsCollected;
    }

    /**
     * @return the current game status.
     */
    public GameStatus getGameStatus() {
        return gameStatus;
    }

    /**
     * @return the most recent life loss cause, or null if no life has been lost.
     */
    public LifeLossCause getLifeLossCause() {
        return lifeLossCause;
    }
}
