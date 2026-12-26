package skat;

import java.util.NoSuchElementException;

/**
 * Точка входа: одна партия или симуляция тысячи раздач.
 */
public class Main {

    private Main() {
    }

    /**
     * Запускает программу.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        long seed = System.currentTimeMillis();
        boolean bots = false;
        boolean simulate = false;

        for (String arg : args) {
            if (arg.startsWith("--seed=")) {
                seed = Long.parseLong(arg.substring("--seed=".length()));
            } else if (arg.equals("--bots")) {
                bots = true;
            } else if (arg.equals("--simulate")) {
                simulate = true;
            } else if (arg.equals("--help")) {
                printUsage();
                return;
            } else {
                System.out.println("Неизвестная опция: " + arg);
                printUsage();
                return;
            }
        }

        if (simulate) {
            Simulation.Report report = Simulation.run(Simulation.DEFAULT_DEALS, seed);
            Simulation.print(report, System.out);
            return;
        }

        Player[] players;
        if (bots) {
            players = new Player[]{
                    new Player("Бот 1", true),
                    new Player("Бот 2", true),
                    new Player("Бот 3", true)
            };
        } else {
            players = new Player[]{
                    new Player("Вы", false),
                    new Player("Бот 1", true),
                    new Player("Бот 2", true)
            };
        }

        Game game = new Game(players, seed, 2, true);
        try {
            game.play();
        } catch (NoSuchElementException exception) {
            System.out.println();
            System.out.println("Ввод закрыт, игра остановлена.");
        }
    }

    private static void printUsage() {
        System.out.println("Скат - консольная игра");
        System.out.println("Запуск: java -jar skat-1.0.0.jar [опции]");
        System.out.println("  --seed=N      зерно генератора");
        System.out.println("  --bots        три бота без человека");
        System.out.println("  --simulate    тысяча раздач и статистика");
        System.out.println("  --help        эта справка");
        System.out.println();
        System.out.println("Карты: C - трефы, S - пики, H - черви, D - бубны (например, S10).");
        System.out.println("Игра: C/S/H/D - масть, G - гранд, N - нуль.");
    }
}
