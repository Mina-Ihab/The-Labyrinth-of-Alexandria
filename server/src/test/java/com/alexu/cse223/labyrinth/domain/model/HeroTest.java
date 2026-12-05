package com.alexu.cse223.labyrinth.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeroTest {

    // Checks the hero's starting position, lives, and teleport state.
    @Test
    void startsWithDefaultValues() {
        Position start = new Position(1, 2);
        Hero hero = new Hero(start);

        assertEquals(start, hero.getPosition());
        assertEquals(Hero.START_LIVES, hero.getLives());
        assertFalse(hero.isJustTeleported());
    }

    // Checks that construction and position updates reject null.
    @Test
    void rejectsNullPositions() {
        assertThrows(IllegalArgumentException.class, () -> new Hero(null));

        Hero hero = new Hero(new Position(1, 1));
        assertThrows(IllegalArgumentException.class, () -> hero.setPosition(null));
    }

    // Checks that losing lives stops at zero.
    @Test
    void loseLifeStopsAtZero() {
        Hero hero = new Hero(new Position(1, 1));

        for (int i = 0; i < Hero.START_LIVES + 1; i++) {
            hero.loseLife();
        }

        assertEquals(0, hero.getLives());
    }

    // Checks that gaining lives stops at the maximum.
    @Test
    void gainLifeStopsAtMaximum() {
        Hero hero = new Hero(new Position(1, 1));

        for (int i = 0; i < Hero.MAX_LIVES + 1; i++) {
            hero.gainLife();
        }

        assertEquals(Hero.MAX_LIVES, hero.getLives());
    }

    // Checks that position and teleport state can be updated.
    @Test
    void updatesPositionAndTeleportState() {
        Hero hero = new Hero(new Position(1, 1));
        Position next = new Position(3, 2);

        hero.setPosition(next);
        hero.setJustTeleported(true);

        assertEquals(next, hero.getPosition());
        assertTrue(hero.isJustTeleported());
    }
}
