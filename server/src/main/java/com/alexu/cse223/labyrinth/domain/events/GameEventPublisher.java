package com.alexu.cse223.labyrinth.domain.events;

import java.util.ArrayList;

public class GameEventPublisher {
    private final ArrayList<GameEventObserver> observer;

    public GameEventPublisher() {
        this.observer = new ArrayList<>();
    }

    public void subscribe(GameEventObserver observer) {
        if (!this.observer.contains(observer))
            this.observer.add(observer);
    }

    public void unsubscribe(GameEventObserver observer) {
        this.observer.remove(observer);
    }

    public void publish(GameEvent gameEvent) {
        for (GameEventObserver gameEventObserver : this.observer) {
            gameEventObserver.onEvent(gameEvent);
        }
    }

}
