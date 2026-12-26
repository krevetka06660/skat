package skat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class RulesTest {

    private static Card card(String code) {
        return Card.parse(code);
    }

    @Test
    void deckHas32CardsAnd120Points() {
        List<Card> deck = Game.makeDeck();
        assertEquals(32, deck.size());
        assertEquals(32, new HashSet<Card>(deck).size());
        int points = 0;
        for (Card card : deck) {
            points += card.points();
        }
        assertEquals(120, points);
    }

    @Test
    void cardsAreParsedAndGivePoints() {
        assertEquals("SA", Card.parse("sa").code());
        assertEquals(11, card("SA").points());
        assertEquals(10, card("S10").points());
        assertEquals(2, card("DJ").points());
        assertEquals(0, card("C7").points());
        assertThrows(IllegalArgumentException.class, () -> Card.parse("X7"));
    }

    @Test
    void suitGameHasElevenTrumpsAndGrandHasFour() {
        List<Card> trumps = Game.trumpOrder("H");
        assertEquals(11, trumps.size());
        assertEquals("CJ", trumps.get(0).code());
        assertEquals("H7", trumps.get(10).code());
        assertEquals(4, Game.trumpOrder("G").size());
        assertTrue(Game.trumpOrder("N").isEmpty());
    }

    @Test
    void jackBeatsAceOfAnotherSuit() {
        List<Card> table = Arrays.asList(card("SA"), card("CJ"), card("S7"));
        assertEquals(1, Game.trickWinnerIndex(table, "H"));
    }

    @Test
    void tenBeatsKingInTrumpSuit() {
        List<Card> table = Arrays.asList(card("SK"), card("S10"));
        assertEquals(1, Game.trickWinnerIndex(table, "S"));
    }

    @Test
    void playerMustFollowSuit() {
        List<Card> hand = Arrays.asList(card("SA"), card("HK"), card("C7"));
        List<Card> legal = Game.legalCards(hand, card("SK"), "G");
        assertEquals(1, legal.size());
        assertEquals(card("SA"), legal.get(0));
    }

    @Test
    void nullGameHasNoTrump() {
        List<Card> table = Arrays.asList(card("SA"), card("HJ"), card("S7"));
        assertEquals(0, Game.trickWinnerIndex(table, "N"));
        assertFalse(Game.isTrump(card("CJ"), "N"));
        assertTrue(Game.isTrump(card("CJ"), "G"));
    }

    @Test
    void matadorsAndGameValueAreCounted() {
        List<Card> hand = Arrays.asList(card("CJ"), card("SJ"), card("HJ"),
                card("C7"), card("S7"), card("H7"), card("D7"),
                card("C8"), card("S8"), card("H8"));
        assertEquals(3, Game.matadors(hand, "G"));
        assertEquals(12, Game.baseValue("C"));
        assertEquals(24, Game.baseValue("G"));
        assertEquals(23, Game.baseValue("N"));
        assertEquals(96, Game.bidValue("G", hand));
    }
}
