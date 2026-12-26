package skat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GameTest {

    private static Player[] bots() {
        return new Player[]{
                new Player("A", true),
                new Player("B", true),
                new Player("C", true)
        };
    }

    @Test
    void declarerWinsWith66Points() {
        Game.Result result = Game.score(0, "G", 18, 1, 66, 6);
        assertTrue(result.won);
        assertEquals(66, result.points);
        assertEquals(48, result.value);
        assertEquals(48, result.score);
        assertFalse(result.schneider);
        assertFalse(result.schwarz);
        assertFalse(result.overbid);
    }

    @Test
    void declarerLosesBelow61Points() {
        Game.Result result = Game.score(0, "G", 18, 1, 55, 5);
        assertFalse(result.won);
        assertEquals(55, result.points);
        assertEquals(-96, result.score);
    }

    @Test
    void overbidGameIsLost() {
        Game.Result result = Game.score(0, "H", 40, 2, 70, 7);
        assertTrue(result.overbid);
        assertFalse(result.won);
        assertEquals(30, result.value);
        assertEquals(-80, result.score);
    }

    @Test
    void schneiderAndSchwarzRaiseValue() {
        Game.Result schneider = Game.score(0, "G", 18, 1, 90, 9);
        assertTrue(schneider.schneider);
        assertFalse(schneider.schwarz);
        assertEquals(3, schneider.multiplier);
        assertEquals(72, schneider.value);

        Game.Result schwarz = Game.score(0, "G", 18, 1, 120, 10);
        assertTrue(schwarz.schneider);
        assertTrue(schwarz.schwarz);
        assertEquals(4, schwarz.multiplier);
        assertEquals(96, schwarz.value);
    }

    @Test
    void nullGameWinsOnlyWithoutTricks() {
        Game.Result won = Game.score(0, "N", 23, 0, 0, 0);
        assertTrue(won.won);
        assertEquals(23, won.score);

        Game.Result lost = Game.score(0, "N", 23, 0, 20, 1);
        assertFalse(lost.won);
        assertEquals(-46, lost.score);
    }

    @Test
    void fullBotGameFinishesAndIsReproducible() {
        Game.Result first = new Game(bots(), 42, 2, false).play();
        Game.Result second = new Game(bots(), 42, 2, false).play();

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(first.game, second.game);
        assertEquals(first.bid, second.bid);
        assertEquals(first.points, second.points);
        assertEquals(first.tricks, second.tricks);
        assertEquals(first.won, second.won);
        assertEquals(first.score, second.score);
        assertTrue(first.points >= 0 && first.points <= 120);
        assertTrue(first.tricks >= 0 && first.tricks <= 10);
    }
}
