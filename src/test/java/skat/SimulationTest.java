package skat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimulationTest {

    @Test
    void thousandDealsAreCounted() {
        Simulation.Report report = Simulation.run(1000, 42);
        assertEquals(1000, report.deals);
        assertEquals(1000, report.played + report.passedOut);
        assertEquals(report.passedOut, report.none.games);

        int suitSum = 0;
        for (Simulation.Stat suit : report.suits) {
            suitSum += suit.games;
        }
        assertEquals(report.suitTotal.games, suitSum);

        int typeSum = report.suitTotal.games + report.grand.games + report.nullGame.games;
        assertEquals(report.played, typeSum);
        assertTrue(report.played > 0);
    }

    @Test
    void sameSeedGivesSameReport() {
        Simulation.Report first = Simulation.run(100, 7);
        Simulation.Report second = Simulation.run(100, 7);

        assertEquals(first.deals, second.deals);
        assertEquals(first.played, second.played);
        assertEquals(first.passedOut, second.passedOut);
        assertSameStat(first.suitTotal, second.suitTotal);
        for (int i = 0; i < first.suits.length; i++) {
            assertSameStat(first.suits[i], second.suits[i]);
        }
        assertSameStat(first.grand, second.grand);
        assertSameStat(first.nullGame, second.nullGame);
        assertSameStat(first.none, second.none);
    }

    @Test
    void statisticsCalculateRates() {
        Simulation.Stat stat = new Simulation.Stat("Тест");
        stat.games = 4;
        stat.wins = 3;
        stat.totalScore = 40;
        stat.totalBid = 80;
        assertEquals(0.75, stat.winRate());
        assertEquals(10.0, stat.averageScore());
        assertEquals(20.0, stat.averageBid());
    }

    @Test
    void zeroDealsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Simulation.run(0, 42));
    }

    private static void assertSameStat(Simulation.Stat first, Simulation.Stat second) {
        assertEquals(first.games, second.games);
        assertEquals(first.wins, second.wins);
        assertEquals(first.totalScore, second.totalScore);
        assertEquals(first.totalBid, second.totalBid);
    }
}
