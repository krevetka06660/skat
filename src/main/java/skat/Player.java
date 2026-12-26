package skat;

import java.util.ArrayList;
import java.util.List;

/**
 * Игрок: имя, признак бота и карты на руке.
 */
public class Player {

    public final String name;

    public final boolean bot;

    public final List<Card> hand = new ArrayList<>();

    /**
     * Создаёт игрока.
     *
     * @param name имя
     * @param bot  true для бота, false для человека
     */
    public Player(String name, boolean bot) {
        this.name = name;
        this.bot = bot;
    }
}
