package skat;

import java.io.Console;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

/**
 * Одна партия в скат: раздача, торговля, выбор игры, прикуп, взятки и подсчёт.
 *
 * <p>Игра хранит почти всё в одном классе, чтобы не разводить лишние слои. Боты и
 * правила вынесены в {@link Bot} и статические методы этого класса.</p>
 */
public class Game {

    public static final int PLAYERS = 3;

    public static final int TRICKS = 10;

    public static final int MIN_BID = 18;

    private final Player[] players;
    private final Random random;
    private final int dealer;
    private final boolean showLog;
    private final List<Card> skat = new ArrayList<>();

    private Scanner in;
    private String game;
    private int bid;
    private int declarer;
    private int matadors;
    private int declarerPoints;
    private int declarerTricks;

    /**
     * Создаёт партию.
     *
     * @param players  ровно три игрока
     * @param seed     зерно генератора
     * @param dealer   место сдающего, 0..2
     * @param showLog  печатать ли ход игры
     * @throws IllegalArgumentException если игроков не три
     */
    public Game(Player[] players, long seed, int dealer, boolean showLog) {
        if (players == null || players.length != PLAYERS) {
            throw new IllegalArgumentException("В скате ровно три игрока");
        }
        this.players = players;
        this.random = new Random(seed);
        this.dealer = Math.floorMod(dealer, PLAYERS);
        this.showLog = showLog;
    }

    /**
     * Играет партию до конца.
     *
     * @return итог или null, если все пасовали
     */
    public Result play() {
        if (showLog) {
            printMemo();
        }
        deal();
        int winner = bidding();
        if (winner < 0) {
            log("Все пасуют, игры нет.");
            return null;
        }
        declarer = winner;
        chooseGame();
        prepareSkat();
        playTricks();

        Result result = score(declarer, game, bid, matadors, declarerPoints, declarerTricks);
        if (showLog) {
            printResult(result);
        }
        return result;
    }

    private void deal() {
        List<Card> deck = makeDeck();
        Collections.shuffle(deck, random);
        for (int i = 0; i < PLAYERS; i++) {
            players[i].hand.clear();
            for (int j = 0; j < 10; j++) {
                players[i].hand.add(deck.remove(0));
            }
        }
        skat.clear();
        skat.add(deck.remove(0));
        skat.add(deck.remove(0));
    }

    private int bidding() {
        boolean[] passed = new boolean[PLAYERS];
        int currentBid = 0;
        int highest = -1;
        int passes = 0;
        int seat = (dealer + 1) % PLAYERS;

        while (passes < 2) {
            if (!passed[seat] && seat != highest) {
                int value = askBid(seat, currentBid);
                if (value == 0) {
                    passed[seat] = true;
                    passes++;
                    log(action(players[seat], "пасуете", "пасует"));
                } else {
                    currentBid = value;
                    highest = seat;
                    log(action(players[seat], "ставите", "ставит") + " " + value);
                }
            }
            seat = (seat + 1) % PLAYERS;
        }

        if (highest < 0) {
            int solo = -1;
            for (int i = 0; i < PLAYERS; i++) {
                if (!passed[i]) {
                    solo = i;
                }
            }
            if (solo < 0) {
                return -1;
            }
            int value = askBid(solo, currentBid);
            if (value == 0) {
                log(action(players[solo], "пасуете", "пасует"));
                return -1;
            }
            currentBid = value;
            highest = solo;
            log(action(players[solo], "ставите", "ставит") + " " + value);
        }

        bid = currentBid;
        return highest;
    }

    private int askBid(int seat, int currentBid) {
        Player player = players[seat];
        if (player.bot) {
            return Bot.bid(player.hand, currentBid);
        }
        while (true) {
            log("Ваши карты: " + player.hand);
            System.out.print("Ставка (больше " + currentBid + ", минимум " + MIN_BID
                    + ") или 'пас' (можно 'pas' или '0'): ");
            String line = readLine();
            if (isPass(line)) {
                return 0;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= MIN_BID && value > currentBid) {
                    return value;
                }
                log("Число должно быть не меньше " + MIN_BID + " и больше " + currentBid + ".");
            } catch (NumberFormatException exception) {
                log("Введите число, 'пас' (или 'pas', '0').");
            }
        }
    }

    private static boolean isPass(String line) {
        return line.equalsIgnoreCase("пас")
                || line.equalsIgnoreCase("pas")
                || line.equalsIgnoreCase("pass")
                || line.equals("0")
                || line.isEmpty();
    }

    private void chooseGame() {
        Player player = players[declarer];
        if (player.bot) {
            game = Bot.chooseGame(player.hand);
        } else {
            game = askGame(player);
        }
        log(action(player, "объявляете", "объявляет") + " игру: " + gameName(game));
    }

    private String askGame(Player player) {
        while (true) {
            log("Ваши карты: " + player.hand);
            System.out.print("Игра (C/S/H/D - масть, G - гранд, N - нуль): ");
            String line = readLine().toUpperCase();
            if (isValidGame(line)) {
                return line;
            }
            log("Неизвестная игра: " + line);
        }
    }

    private void prepareSkat() {
        Player player = players[declarer];
        player.hand.addAll(skat);
        log(action(player, "берёте", "берёт") + " прикуп: " + skat);

        matadors = matadors(new ArrayList<>(player.hand), game);

        List<Card> discarded;
        if (player.bot) {
            discarded = Bot.discard(player.hand, game);
        } else {
            discarded = askDiscard(player);
        }
        for (Card card : discarded) {
            player.hand.remove(card);
        }
        skat.clear();
        skat.addAll(discarded);
        log(action(player, "сносите", "сносит") + ": " + discarded);
    }

    private List<Card> askDiscard(Player player) {
        while (true) {
            log("Ваши карты: " + player.hand);
            System.out.print("Что снести? Две карты через пробел (например, C7 D9): ");
            String[] parts = readLine().split("\\s+");
            if (parts.length != 2) {
                log("Нужно ровно две карты.");
                continue;
            }
            try {
                Card first = Card.parse(parts[0]);
                Card second = Card.parse(parts[1]);
                if (first.equals(second)) {
                    log("Карты должны быть разными.");
                } else if (!player.hand.contains(first) || !player.hand.contains(second)) {
                    log("Таких карт нет на руке.");
                } else {
                    List<Card> result = new ArrayList<>();
                    result.add(first);
                    result.add(second);
                    return result;
                }
            } catch (IllegalArgumentException exception) {
                log("Не удалось разобрать карту: " + exception.getMessage());
            }
        }
    }

    private void playTricks() {
        declarerPoints = 0;
        declarerTricks = 0;
        int leader = (dealer + 1) % PLAYERS;

        for (int number = 0; number < TRICKS; number++) {
            List<Card> table = new ArrayList<>();
            int seat = leader;
            for (int step = 0; step < PLAYERS; step++) {
                Player player = players[seat];
                Card led = table.isEmpty() ? null : table.get(0);
                List<Card> legal = legalCards(player.hand, led, game);
                Card card;
                if (player.bot) {
                    card = Bot.play(seat, table, legal, game, declarer);
                } else {
                    card = askCard(player, legal);
                }
                player.hand.remove(card);
                table.add(card);
                log(action(player, "ходите", "ходит") + " " + card);
                seat = (seat + 1) % PLAYERS;
            }

            int winner = (leader + trickWinnerIndex(table, game)) % PLAYERS;
            int points = trickPoints(table);
            if (winner == declarer) {
                declarerPoints += points;
                declarerTricks++;
            }
            log("Взятка " + (number + 1) + ": " + table + " - "
                    + action(players[winner], "забрали", "забрал") + " (очков: " + points + ")");
            leader = winner;
        }
    }

    private Card askCard(Player player, List<Card> legal) {
        while (true) {
            log("Ваши карты: " + player.hand);
            log("Можно сыграть: " + legal);
            System.out.print("Ваш ход: ");
            String line = readLine();
            try {
                Card card = Card.parse(line);
                if (legal.contains(card)) {
                    return card;
                }
                log("Так ходить нельзя.");
            } catch (IllegalArgumentException exception) {
                log("Не удалось разобрать карту: " + line);
            }
        }
    }

    private String readLine() {
        System.out.flush();
        Console console = System.console();
        if (console != null) {
            String line = console.readLine();
            if (line == null) {
                throw new NoSuchElementException("Ввод закрыт");
            }
            return line.trim();
        }
        if (in == null) {
            in = new Scanner(System.in, "UTF-8");
        }
        return in.nextLine().trim();
    }

    private static String action(Player player, String human, String bot) {
        return player.bot ? player.name + " " + bot : "Вы " + human;
    }

    private void log(String text) {
        if (showLog) {
            System.out.println(text);
        }
    }

    private void printMemo() {
        log("Памятка:");
        log("  Масти: C - трефы, S - пики, H - черви, D - бубны.");
        log("  Достоинства: 7, 8, 9, 10, J - валет, Q - дама, K - король, A - туз.");
        log("  Карта - это масть + достоинство: C7 - семёрка треф, H10 - десятка червей, "
                + "SA - туз пик, DK - король бубен.");
        log("  Заказ: C/S/H/D - масть, G - гранд, N - нуль. Ставка - число или 'пас' (можно 'pas' или '0').");
        log("");
    }

    private void printResult(Result result) {
        log("");
        log("Итог: " + action(players[result.declarer],
                result.won ? "выиграли" : "проиграли",
                result.won ? "выиграл" : "проиграл") + ", " + gameName(result.game));
        log("  ставка " + result.bid + ", штихены " + result.matadors
                + ", множитель " + result.multiplier + ", стоимость " + result.value);
        if (result.game.equals("N")) {
            log("  взяток у объявляющего: " + result.tricks);
        } else {
            log("  очки объявляющего: " + result.points + ", взяток: " + result.tricks
                    + ", шнайдер: " + yesNo(result.schneider)
                    + ", шварц: " + yesNo(result.schwarz));
        }
        if (result.overbid) {
            log("  перебор: ставка больше стоимости игры");
        }
        log("  счёт объявляющего: " + (result.score > 0 ? "+" : "") + result.score);
    }

    private static String yesNo(boolean value) {
        return value ? "да" : "нет";
    }

    /**
     * Создаёт стандартную колоду из 32 карт.
     *
     * @return колода
     */
    public static List<Card> makeDeck() {
        String[] suits = {"C", "S", "H", "D"};
        String[] ranks = {"7", "8", "9", "10", "J", "Q", "K", "A"};
        List<Card> deck = new ArrayList<>();
        for (String suit : suits) {
            for (String rank : ranks) {
                deck.add(new Card(suit, rank));
            }
        }
        return deck;
    }

    /**
     * Проверяет, допустим ли код игры.
     *
     * @param game C, S, H, D, G или N
     * @return true, если код известен
     */
    public static boolean isValidGame(String game) {
        return "C".equals(game) || "S".equals(game) || "H".equals(game)
                || "D".equals(game) || "G".equals(game) || "N".equals(game);
    }

    /**
     * Возвращает русское название игры.
     *
     * @param game код игры
     * @return название
     */
    public static String gameName(String game) {
        if ("C".equals(game)) {
            return "трефы";
        }
        if ("S".equals(game)) {
            return "пики";
        }
        if ("H".equals(game)) {
            return "черви";
        }
        if ("D".equals(game)) {
            return "бубны";
        }
        if ("G".equals(game)) {
            return "гранд";
        }
        if ("N".equals(game)) {
            return "нуль";
        }
        return game;
    }

    /**
     * Возвращает базовую стоимость игры.
     *
     * @param game код игры
     * @return 9, 10, 11, 12, 24 или 23
     */
    public static int baseValue(String game) {
        if ("C".equals(game)) {
            return 12;
        }
        if ("S".equals(game)) {
            return 11;
        }
        if ("H".equals(game)) {
            return 10;
        }
        if ("D".equals(game)) {
            return 9;
        }
        if ("G".equals(game)) {
            return 24;
        }
        if ("N".equals(game)) {
            return 23;
        }
        throw new IllegalArgumentException("Неизвестная игра: " + game);
    }

    /**
     * Возвращает козырные карты от старшей к младшей.
     *
     * @param game код игры
     * @return список козырей; для нуля пустой
     */
    public static List<Card> trumpOrder(String game) {
        List<Card> trumps = new ArrayList<>();
        if ("N".equals(game)) {
            return trumps;
        }
        if (!isValidGame(game)) {
            throw new IllegalArgumentException("Неизвестная игра: " + game);
        }
        trumps.add(new Card("C", "J"));
        trumps.add(new Card("S", "J"));
        trumps.add(new Card("H", "J"));
        trumps.add(new Card("D", "J"));
        if (!"G".equals(game)) {
            String[] ranks = {"A", "10", "K", "Q", "9", "8", "7"};
            for (String rank : ranks) {
                trumps.add(new Card(game, rank));
            }
        }
        return trumps;
    }

    /**
     * Считает штихены: сколько старших козырей подряд есть на руках или не хватает.
     *
     * @param cards карты игрока
     * @param game  код игры
     * @return число штихенов
     */
    public static int matadors(List<Card> cards, String game) {
        if ("N".equals(game)) {
            return 0;
        }
        List<Card> trumps = trumpOrder(game);
        boolean with = cards.contains(trumps.get(0));
        int count = 0;
        for (Card trump : trumps) {
            boolean has = cards.contains(trump);
            if (with ? has : !has) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    /**
     * Стоимость игры до розыгрыша - по ней торгуются.
     *
     * @param game  код игры
     * @param cards карты игрока
     * @return стоимость
     */
    public static int bidValue(String game, List<Card> cards) {
        if ("N".equals(game)) {
            return 23;
        }
        return baseValue(game) * (1 + matadors(cards, game));
    }

    /**
     * Проверяет, козырная ли карта в данной игре.
     *
     * @param card карта
     * @param game код игры
     * @return true, если карта козырная
     */
    public static boolean isTrump(Card card, String game) {
        if ("N".equals(game)) {
            return false;
        }
        if ("J".equals(card.rank)) {
            return true;
        }
        return !"G".equals(game) && card.suit.equals(game);
    }

    /**
     * Возвращает силу карты: козыри старше некозырей.
     *
     * @param card карта
     * @param game код игры
     * @return сила карты
     */
    public static int strength(Card card, String game) {
        if (isTrump(card, game)) {
            if ("J".equals(card.rank)) {
                return 100 + (4 - "CSHD".indexOf(card.suit));
            }
            return 50 + rankStrength(card.rank);
        }
        return rankStrength(card.rank);
    }

    private static int rankStrength(String rank) {
        if ("A".equals(rank)) {
            return 8;
        }
        if ("10".equals(rank)) {
            return 7;
        }
        if ("K".equals(rank)) {
            return 6;
        }
        if ("Q".equals(rank)) {
            return 5;
        }
        if ("J".equals(rank)) {
            return 4;
        }
        if ("9".equals(rank)) {
            return 3;
        }
        if ("8".equals(rank)) {
            return 2;
        }
        if ("7".equals(rank)) {
            return 1;
        }
        return 0;
    }

    /**
     * Возвращает допустимые карты для хода.
     *
     * @param hand карты игрока
     * @param led  карта, с которой пошли, или null для первого хода
     * @param game код игры
     * @return допустимые карты
     */
    public static List<Card> legalCards(List<Card> hand, Card led, String game) {
        List<Card> result = new ArrayList<>();
        if (led == null) {
            result.addAll(hand);
            return result;
        }
        boolean ledTrump = isTrump(led, game);
        for (Card card : hand) {
            if (ledTrump) {
                if (isTrump(card, game)) {
                    result.add(card);
                }
            } else if (!isTrump(card, game) && card.suit.equals(led.suit)) {
                result.add(card);
            }
        }
        if (result.isEmpty()) {
            result.addAll(hand);
        }
        return result;
    }

    /**
     * Проверяет, забирает ли карта взятку.
     *
     * @param candidate проверяемая карта
     * @param best      карта, которая сейчас забирает взятку
     * @param led       карта, с которой пошли
     * @param game      код игры
     * @return true, если карта старше
     */
    public static boolean beats(Card candidate, Card best, Card led, String game) {
        boolean candidateTrump = isTrump(candidate, game);
        boolean bestTrump = isTrump(best, game);
        if (candidateTrump != bestTrump) {
            return candidateTrump;
        }
        if (candidateTrump) {
            return strength(candidate, game) > strength(best, game);
        }
        if (!candidate.suit.equals(led.suit)) {
            return false;
        }
        if (!best.suit.equals(led.suit)) {
            return true;
        }
        return strength(candidate, game) > strength(best, game);
    }

    /**
     * Возвращает номер карты в порядке хода, которая забирает взятку.
     *
     * @param table карты взятки
     * @param game  код игры
     * @return индекс победившей карты
     */
    public static int trickWinnerIndex(List<Card> table, String game) {
        int best = 0;
        for (int i = 1; i < table.size(); i++) {
            if (beats(table.get(i), table.get(best), table.get(0), game)) {
                best = i;
            }
        }
        return best;
    }

    /**
     * Считает очки взятки.
     *
     * @param table карты взятки
     * @return сумма очков
     */
    public static int trickPoints(List<Card> table) {
        int sum = 0;
        for (Card card : table) {
            sum += card.points();
        }
        return sum;
    }

    /**
     * Считает итог игры по уже известным очкам и взяткам.
     *
     * @param declarer  место объявляющего
     * @param game      код игры
     * @param bid       ставка
     * @param matadors  штихены
     * @param points    очки объявляющего
     * @param tricks    взятки объявляющего
     * @return итог
     */
    public static Result score(int declarer, String game, int bid, int matadors,
                               int points, int tricks) {
        Result result = new Result();
        result.declarer = declarer;
        result.game = game;
        result.bid = bid;
        result.matadors = matadors;
        result.points = points;
        result.tricks = tricks;

        if ("N".equals(game)) {
            result.multiplier = 1;
            result.value = 23;
            result.overbid = bid > result.value;
            result.won = tricks == 0 && !result.overbid;
            result.score = result.won ? result.value : -2 * Math.max(result.value, bid);
            return result;
        }

        result.schneider = points >= 90 || points <= 30;
        result.schwarz = tricks == 0 || tricks == 10;
        result.multiplier = 1 + matadors
                + (result.schneider ? 1 : 0) + (result.schwarz ? 1 : 0);
        result.value = baseValue(game) * result.multiplier;
        result.overbid = bid > result.value;
        result.won = points >= 61 && !result.overbid;
        result.score = result.won ? result.value : -2 * Math.max(result.value, bid);
        return result;
    }

    /**
     * Итог одной партии.
     */
    public static class Result {

        public int declarer;

        public String game;

        public int bid;

        public int matadors;

        public int multiplier;

        public int value;

        public int points;

        public int tricks;

        public boolean schneider;

        public boolean schwarz;

        public boolean overbid;

        public boolean won;

        public int score;
    }
}
