package skat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class BotTest {

    private static List<Card> cards(String... codes) {
        List<Card> result = new ArrayList<>();
        for (String code : codes) {
            result.add(Card.parse(code));
        }
        return result;
    }

    @Test
    void nullIsEvaluatedByLowCards() {
        List<Card> low = cards("S7", "H7", "D7", "C7", "S8", "H8", "D8", "C8", "S9", "H9");
        List<Card> high = cards("SA", "HA", "DA", "CA", "S10", "H10", "D10", "C10", "SK", "HK");
        assertEquals(23, Bot.evaluate(low, "N"));
        assertEquals(0, Bot.evaluate(high, "N"));
    }

    @Test
    void suitGameValuesItsTrumpCardsMoreThanGrand() {
        List<Card> hand = cards("SJ", "SA", "S10", "SK", "S9", "S8", "S7", "HA", "C7", "D7");
        assertTrue(Bot.evaluate(hand, "S") > Bot.evaluate(hand, "G"));
    }

    @Test
    void botPassesWithWeakHand() {
        List<Card> hand = cards("SK", "HK", "DK", "CK", "SQ", "HQ", "DQ", "CQ", "S9", "H9");
        assertEquals(0, Bot.bid(hand, 0));
    }

    @Test
    void botBidsNullWithLowHand() {
        List<Card> hand = cards("S7", "H7", "D7", "C7", "S8", "H8", "D8", "C8", "S9", "H9");
        assertEquals(18, Bot.bid(hand, 0));
        assertEquals("N", Bot.chooseGame(hand));
    }

    @Test
    void botDoesNotChooseNullWithStrongAlternative() {
        List<Card> hand = cards("CJ", "SJ", "HJ", "DJ", "C7", "S7", "H7", "D7", "C8", "S8");
        assertEquals(23, Bot.evaluate(hand, "N"));
        assertNotEquals("N", Bot.chooseGame(hand));
    }

    @Test
    void normalDiscardKeepsTrumpsAndRemovesLowCards() {
        List<Card> hand = cards("CJ", "SJ", "HJ", "DJ", "C7", "S7", "H7", "D7",
                "C8", "S8", "H8", "D8");
        List<Card> discarded = Bot.discard(hand, "G");
        for (Card card : discarded) {
            assertFalse(Game.isTrump(card, "G"));
            assertEquals(0, card.points());
        }
    }

    @Test
    void nullDiscardRemovesHighCards() {
        List<Card> hand = cards("SA", "HA", "SK", "HK", "SQ", "HQ",
                "SJ", "HJ", "S10", "H10", "S9", "H9");
        List<Card> discarded = Bot.discard(hand, "N");
        assertEquals(new HashSet<Card>(Arrays.asList(Card.parse("SA"), Card.parse("HA"))),
                new HashSet<Card>(discarded));
    }
}
