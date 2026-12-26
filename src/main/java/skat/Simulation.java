package skat;

import java.io.PrintStream;
import java.util.Locale;

/**
 * Пакетная симуляция: тысяча раздач тремя ботами и статистика по видам заказов.
 */
public class Simulation {

    public static final int DEFAULT_DEALS = 1000;

    private Simulation() {
    }

    /**
     * Статистика по одному виду заказа.
     */
    public static class Stat {

        public final String name;

        public int games;

        public int wins;

        public int totalScore;

        public int totalBid;

        Stat(String name) {
            this.name = name;
        }

        /**
         * Доля побед.
         *
         * @return число от 0 до 1
         */
        public double winRate() {
            return games == 0 ? 0.0 : (double) wins / games;
        }

        /**
         * Средний счёт объявляющего.
         *
         * @return среднее или 0
         */
        public double averageScore() {
            return games == 0 ? 0.0 : (double) totalScore / games;
        }

        /**
         * Средняя ставка.
         *
         * @return среднее или 0
         */
        public double averageBid() {
            return games == 0 ? 0.0 : (double) totalBid / games;
        }

        void add(Game.Result result) {
            games++;
            if (result.won) {
                wins++;
            }
            totalScore += result.score;
            totalBid += result.bid;
        }
    }

    /**
     * Итог симуляции.
     */
    public static class Report {

        public int deals;

        public int played;

        public int passedOut;

        public final Stat suitTotal = new Stat("Мастевые");

        public final Stat[] suits = {
                new Stat("Трефы"), new Stat("Пики"), new Stat("Черви"), new Stat("Бубны")
        };

        public final Stat grand = new Stat("Гранд");

        public final Stat nullGame = new Stat("Нуль");

        public final Stat none = new Stat("Без заказа");

        void add(Game.Result result) {
            played++;
            if ("C".equals(result.game)) {
                suitTotal.add(result);
                suits[0].add(result);
            } else if ("S".equals(result.game)) {
                suitTotal.add(result);
                suits[1].add(result);
            } else if ("H".equals(result.game)) {
                suitTotal.add(result);
                suits[2].add(result);
            } else if ("D".equals(result.game)) {
                suitTotal.add(result);
                suits[3].add(result);
            } else if ("G".equals(result.game)) {
                grand.add(result);
            } else if ("N".equals(result.game)) {
                nullGame.add(result);
            }
        }

        void addPassed() {
            passedOut++;
            none.games++;
        }
    }

    /**
     * Играет несколько раздач тремя ботами.
     *
     * @param deals число раздач, больше нуля
     * @param seed  зерно генератора
     * @return статистика
     * @throws IllegalArgumentException если раздач меньше одной
     */
    public static Report run(int deals, long seed) {
        if (deals < 1) {
            throw new IllegalArgumentException("Нужна хотя бы одна раздача");
        }
        Report report = new Report();
        report.deals = deals;

        for (int number = 0; number < deals; number++) {
            Player[] players = {
                    new Player("Бот 1", true),
                    new Player("Бот 2", true),
                    new Player("Бот 3", true)
            };
            Game game = new Game(players, seed + number, number % Game.PLAYERS, false);
            Game.Result result = game.play();
            if (result == null) {
                report.addPassed();
            } else {
                report.add(result);
            }
        }
        return report;
    }

    /**
     * Печатает отчёт.
     *
     * @param report отчёт
     * @param out    поток вывода
     */
    public static void print(Report report, PrintStream out) {
        out.println();
        out.println("Симуляция: " + report.deals + " раздач тремя ботами");
        out.printf(Locale.ROOT, "Состоялось игр: %d, все пасуют: %d%n",
                report.played, report.passedOut);
        out.println();
        out.printf(Locale.ROOT, "%-16s %6s %8s %7s %9s %11s %10s%n",
                "Заказ", "Игр", "Доля", "Побед", "Винрейт", "Ср. ставка", "Ср. счёт");
        printRow(out, report.suitTotal, report.deals);
        for (Stat suit : report.suits) {
            printRow(out, suit, report.deals);
        }
        printRow(out, report.grand, report.deals);
        printRow(out, report.nullGame, report.deals);
        printRow(out, report.none, report.deals);
    }

    private static void printRow(PrintStream out, Stat stat, int deals) {
        out.printf(Locale.ROOT, "%-16s %6d %7.1f%% %6d %8.1f%% %11.1f %10.1f%n",
                stat.name,
                stat.games,
                100.0 * stat.games / deals,
                stat.wins,
                100.0 * stat.winRate(),
                stat.averageBid(),
                stat.averageScore());
    }
}
