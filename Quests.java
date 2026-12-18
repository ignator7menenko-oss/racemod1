package com.racemod;

import java.util.List;

/** Задания трех уровней. На каждом уровне в сумме 100 ОП. */
public final class Quests {
    public record Quest(String id, String name, int goal, int op) {}

    private static Quest q(String id, String name, int goal, int op) { return new Quest(id, name, goal, op); }

    public static List<Quest> of(int tier) {
        return switch (tier) {
            case 1 -> TIER1;
            case 2 -> TIER2;
            default -> TIER3;
        };
    }

    private static final List<Quest> TIER1 = List.of(
            q("logs", "Срубить бревна", 32, 5),
            q("stone", "Добыть камень", 64, 5),
            q("pickaxe", "Сделать каменную кирку", 1, 5),
            q("eat", "Съесть порции еды", 15, 5),
            q("zombies", "Убить зомби", 10, 10),
            q("skeletons", "Убить скелетов", 10, 10),
            q("iron", "Переплавить железные слитки", 16, 10),
            q("wheat", "Собрать пшеницу", 32, 10),
            q("walk1", "Пройти блоки", 3000, 10),
            q("diamonds3", "Добыть алмазную руду", 3, 15),
            q("iron_armor", "Полная железная броня", 4, 15));

    private static final List<Quest> TIER2 = List.of(
            q("nether", "Попасть в Незер", 1, 5),
            q("breed", "Развести животных", 10, 5),
            q("monsters", "Убить монстров", 30, 10),
            q("diamonds20", "Добыть алмазную руду", 20, 10),
            q("pearls", "Добыть жемчуг Края", 16, 10),
            q("enchant", "Зачаровать предметы", 5, 10),
            q("trade", "Сделки с жителями", 20, 10),
            q("wither_skeletons", "Убить визер-скелетов", 5, 15),
            q("blaze_rods", "Добыть стержни ифрита", 10, 10),
            q("diamond_armor", "Полная алмазная броня", 4, 15));

    private static final List<Quest> TIER3 = List.of(
            q("dragon", "Победить дракона Края", 1, 20),
            q("walk3", "Пройти пешком блоки", 40000, 20),
            q("netherite", "Сделать незеритовый слиток", 1, 10),
            q("elytra", "Найти элитры", 1, 10),
            q("elder", "Победить древнего стража", 1, 10),
            q("raid", "Победить в рейде", 1, 10),
            q("emeralds", "Собрать изумруды", 64, 5),
            q("beacon", "Открыть работающий маяк", 1, 10),
            q("shulker", "Сделать шалкеровый ящик", 1, 5));
}
