
package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

/**
 * Tests the behavior of the GameEventPublisher.
 */
class GameEventPublisherTest {

    private GameEventPublisher publisher;
    private GameEventObserver observer;

    /**
     * Initializes the publisher and mock observer before each test.
     */
    @BeforeEach
    void setUp() {
        publisher = new GameEventPublisher();

        // Create a mock observer to verify event notifications.
        observer = mock(GameEventObserver.class);
    }

    /**
     * Tests that a subscribed observer receives a published event.
     */
    @Test
    void subscribedObserverReceivesPublishedEvent() {
        publisher.subscribe(observer);

        GameEvent event = new HeroMoved(
                new Position(1, 1),
                new Position(2, 1)
        );

        publisher.publish(event);

        // Verify that the observer receives the published event.
        verify(observer).onEvent(event);
    }

    /**
     * Tests that an unsubscribed observer does not receive published events.
     */
    @Test
    void unsubscribedObserverDoesNotReceivePublishedEvent() {
        publisher.subscribe(observer);
        publisher.unsubscribe(observer);

        GameEvent event = new HeroMoved(
                new Position(1, 1),
                new Position(2, 1)
        );

        publisher.publish(event);

        // Verify that the observer is not notified.
        verify(observer, never()).onEvent(any());
    }

    /**
     * Tests that multiple subscribed observers receive the same event.
     */
    @Test
    void multipleObserversReceivePublishedEvent() {
        GameEventObserver secondObserver = mock(GameEventObserver.class);

        publisher.subscribe(observer);
        publisher.subscribe(secondObserver);

        GameEvent event = new HeroMoved(
                new Position(1, 1),
                new Position(2, 1)
        );

        publisher.publish(event);

        // Verify that both observers receive the event.
        verify(observer).onEvent(event);
        verify(secondObserver).onEvent(event);
    }

    /**
     * Tests that an observer receives every published event
     * while it remains subscribed.
     */
    @Test
    void observerReceivesEveryPublishedEvent() {
        publisher.subscribe(observer);

        GameEvent firstEvent = new HeroMoved(
                new Position(1, 1),
                new Position(2, 1)
        );

        GameEvent secondEvent = new HeroMoved(
                new Position(2, 1),
                new Position(3, 1)
        );

        publisher.publish(firstEvent);
        publisher.publish(secondEvent);

        // Verify that the observer receives both events.
        verify(observer).onEvent(firstEvent);
        verify(observer).onEvent(secondEvent);

        // Verify that no additional notifications occur.
        verifyNoMoreInteractions(observer);
    }
}

