package skat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Простой бот: оценивает руку для каждого вида игры, торгуется, сносит карты и ходит.
 *
 * <p>Для масти и гранда бот считает потенциальные взятки, для нуля - опасность старших
 * карт. Перед торговлей перебираются все четыре масти, гранд и нуль.</p>
 */
public class Bot {

    private Bot() {
    }

    /**
     * Называет ставку: на единицу больше текущей, если рука позволяет.
     *
     * @param hand       десять карт
     * @param currentBid текущая ставка
     * @return ставка или 0, если надо пасовать
     */
    public static int bid(List<Card> hand, int currentBid) {
        int limit = limit(hand, chooseGame(hand));
        if (limit < Game.MIN_BID || limit <= currentBid) {
            return 0;
        }
        int value = Math.max(Game.MIN_BID, currentBid + 1);
        return value <= limit ? value : 0;
    }

    /**
     * Выбирает лучшую игру для руки.
     *
     * @param hand десять карт
     * @return код игры: C, S, H, D, G или N
     */
    public static String chooseGame(List<Card> hand) {
        String[] games = {"N", "C", "S", "H", "D", "G"};
        String best = "N";
        int bestLimit = -1;
        for (String game : games) {
            int current = limit(hand, game);
            if (current > bestLimit) {
                best = game;
                bestLimit = current;
            }
        }
        return best;
    }

    /**
     * Возвращает предел ставки для конкретной игры.
     *
     * @param hand десять карт
     * @param game код игры
     * @return минимум из стоимости игры и оценки руки
     */
    public static int limit(List<Card> hand, String game) {
        return Math.min(Game.bidValue(game, hand), evaluate(hand, game));
    }

    /**
     * Оценивает руку для игры.
     *
     * <p>Для масти и гранда считаются валеты, туз и десятка козырной масти, боковые тузы
     * и пары боковых десяток. Меньше четырёх взяток - игра не подходит. Для нуля считается
     * опасность старших карт; две самые опасные карты бот рассчитывает снести.</p>
     *
     * @param hand десять карт
     * @param game код игры
     * @return предел ставки или 0, если игра не подходит
     */
    public static int evaluate(List<Card> hand, String game) {
        if ("N".equals(game)) {
            return nullDanger(hand) <= 6 ? 23 : 0;
        }

        int tricks = 0;
        for (Card card : hand) {
            if ("J".equals(card.rank)) {
                tricks++;
            }
        }

        if (!"G".equals(game)) {
            for (Card card : hand) {
                if (card.suit.equals(game)
                        && ("A".equals(card.rank) || "10".equals(card.rank))) {
                    tricks++;
                }
            }
        }

        for (Card card : hand) {
            if ("A".equals(card.rank) && !Game.isTrump(card, game)) {
                tricks++;
            }
        }

        int tens = 0;
        for (Card card : hand) {
            if ("10".equals(card.rank) && !Game.isTrump(card, game)) {
                tens++;
            }
        }
        tricks += tens / 2;

        if (tricks < 4) {
            return 0;
        }
        return 18 + 5 * tricks;
    }

    private static int nullDanger(List<Card> hand) {
        int[] dangers = new int[hand.size()];
        for (int i = 0; i < hand.size(); i++) {
            dangers[i] = dangerOf(hand.get(i));
        }
        Arrays.sort(dangers);

        int danger = 0;
        for (int i = 0; i < dangers.length - 2; i++) {
            danger += dangers[i];
        }
        return danger;
    }

    private static int dangerOf(Card card) {
        if ("A".equals(card.rank)) {
            return 5;
        }
        if ("10".equals(card.rank)) {
            return 4;
        }
        if ("K".equals(card.rank)) {
            return 3;
        }
        if ("Q".equals(card.rank) || "J".equals(card.rank)) {
            return 2;
        }
        if ("9".equals(card.rank)) {
            return 1;
        }
        if ("8".equals(card.rank)) {
            return 0;
        }
        return -1;
    }

    /**
     * Выбирает две карты для сноса в прикуп.
     *
     * <p>В нуле сносятся самые старшие карты, в остальных играх - слабейшие, причём
     * козыри бот старается сохранить.</p>
     *
     * @param hand двенадцать карт
     * @param game код игры
     * @return две карты
     */
    public static List<Card> discard(List<Card> hand, String game) {
        List<Card> copy = new ArrayList<>(hand);
        List<Card> result = new ArrayList<>();
        for (int step = 0; step < 2; step++) {
            Card worst = null;
            int worstScore = Integer.MIN_VALUE;
            for (Card card : copy) {
                int score = discardScore(card, game);
                if (worst == null || score > worstScore) {
                    worst = card;
                    worstScore = score;
                }
            }
            result.add(worst);
            copy.remove(worst);
        }
        return result;
    }

    private static int discardScore(Card card, String game) {
        if ("N".equals(game)) {
            return card.points() * 10 + Game.strength(card, game);
        }
        if (Game.isTrump(card, game)) {
            return -1000;
        }
        return -card.points() * 10 - Game.strength(card, game);
    }

    /**
     * Выбирает карту для хода.
     *
     * @param seat     место игрока
     * @param table    карты, уже лежащие на столе
     * @param legal    допустимые карты
     * @param game     код игры
     * @param declarer место объявляющего
     * @return карта
     */
    public static Card play(int seat, List<Card> table, List<Card> legal,
                            String game, int declarer) {
        boolean isDeclarer = seat == declarer;

        if (table.isEmpty()) {
            if ("N".equals(game)) {
                return isDeclarer ? lowest(legal, game) : highest(legal, game);
            }
            if (isDeclarer) {
                List<Card> trumps = new ArrayList<>();
                for (Card card : legal) {
                    if (Game.isTrump(card, game)) {
                        trumps.add(card);
                    }
                }
                return highest(trumps.isEmpty() ? legal : trumps, game);
            }
            return lowest(legal, game);
        }

        if ("N".equals(game)) {
            if (isDeclarer) {
                return avoidWinning(table, legal, game);
            }
            List<Card> winning = winningCards(table, legal, game);
            return winning.isEmpty() ? lowest(legal, game) : lowest(winning, game);
        }

        if (isDeclarer || table.size() == 2 || Game.trickPoints(table) >= 10) {
            List<Card> winning = winningCards(table, legal, game);
            if (!winning.isEmpty()) {
                return lowest(winning, game);
            }
        }
        return lowest(legal, game);
    }

    private static List<Card> winningCards(List<Card> table, List<Card> legal, String game) {
        Card led = table.get(0);
        Card best = table.get(Game.trickWinnerIndex(table, game));
        List<Card> result = new ArrayList<>();
        for (Card card : legal) {
            if (Game.beats(card, best, led, game)) {
                result.add(card);
            }
        }
        return result;
    }

    private static Card avoidWinning(List<Card> table, List<Card> legal, String game) {
        Card led = table.get(0);
        Card best = table.get(Game.trickWinnerIndex(table, game));
        List<Card> losing = new ArrayList<>();
        for (Card card : legal) {
            if (!Game.beats(card, best, led, game)) {
                losing.add(card);
            }
        }
        return lowest(losing.isEmpty() ? legal : losing, game);
    }

    private static Card lowest(List<Card> cards, String game) {
        Card best = null;
        for (Card card : cards) {
            if (best == null) {
                best = card;
            } else if (Game.strength(card, game) < Game.strength(best, game)) {
                best = card;
            } else if (Game.strength(card, game) == Game.strength(best, game)
                    && card.points() < best.points()) {
                best = card;
            }
        }
        return best;
    }

    private static Card highest(List<Card> cards, String game) {
        Card best = null;
        for (Card card : cards) {
            if (best == null) {
                best = card;
            } else if (Game.strength(card, game) > Game.strength(best, game)) {
                best = card;
            } else if (Game.strength(card, game) == Game.strength(best, game)
                    && card.points() > best.points()) {
                best = card;
            }
        }
        return best;
    }
}
