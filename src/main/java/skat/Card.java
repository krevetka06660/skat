package skat;

import java.util.Arrays;
import java.util.List;

/**
 * Игровая карта.
 *
 * <p>Масть задаётся буквой: C - трефы, S - пики, H - черви, D - бубны. Достоинство -
 * строкой: 7, 8, 9, 10, J, Q, K или A.</p>
 */
public class Card {

    private static final String SUITS = "CSHD";
    private static final List<String> RANKS =
            Arrays.asList("7", "8", "9", "10", "J", "Q", "K", "A");

    public final String suit;

    public final String rank;

    /**
     * Создаёт карту.
     *
     * @param suit масть, одна из букв C, S, H, D
     * @param rank достоинство: 7, 8, 9, 10, J, Q, K или A
     * @throws IllegalArgumentException если масть или достоинство неизвестны
     */
    public Card(String suit, String rank) {
        if (suit == null || suit.length() != 1 || !SUITS.contains(suit)) {
            throw new IllegalArgumentException("Неизвестная масть: " + suit);
        }
        if (rank == null || !RANKS.contains(rank)) {
            throw new IllegalArgumentException("Неизвестное достоинство: " + rank);
        }
        this.suit = suit;
        this.rank = rank;
    }

    /**
     * Разбирает карту по коду, например "C7", "S10" или "HA".
     *
     * @param code код карты
     * @return карта
     * @throws IllegalArgumentException если код не похож на карту
     */
    public static Card parse(String code) {
        if (code == null) {
            throw new IllegalArgumentException("Пустой код карты");
        }
        String text = code.trim().toUpperCase();
        if (text.length() < 2) {
            throw new IllegalArgumentException("Нехороший код карты: " + code);
        }
        return new Card(text.substring(0, 1), text.substring(1));
    }

    /**
     * Возвращает очки за карту.
     *
     * @return туз - 11, десятка - 10, король - 4, дама - 3, валет - 2, остальные - 0
     */
    public int points() {
        switch (rank) {
            case "A":
                return 11;
            case "10":
                return 10;
            case "K":
                return 4;
            case "Q":
                return 3;
            case "J":
                return 2;
            default:
                return 0;
        }
    }

    /**
     * Возвращает код карты для вывода и ввода.
     *
     * @return например "S10"
     */
    public String code() {
        return suit + rank;
    }

    /**
     * Сравнивает карты по масти и достоинству.
     *
     * @param other другой объект
     * @return true, если это та же карта
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Card)) {
            return false;
        }
        Card card = (Card) other;
        return suit.equals(card.suit) && rank.equals(card.rank);
    }

    /**
     * Возвращает хеш-код карты.
     *
     * @return хеш-код
     */
    @Override
    public int hashCode() {
        return 31 * suit.hashCode() + rank.hashCode();
    }

    /**
     * Возвращает код карты.
     *
     * @return код карты
     */
    @Override
    public String toString() {
        return code();
    }
}
