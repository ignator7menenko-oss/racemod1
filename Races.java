package com.racemod;

import java.util.ArrayList;
import java.util.List;

/** Все числа мода: расы, деревья прокачки и пороги. */
public final class Races {
    public enum Stat { HEALTH, SPEED, MINING, HUNGER, MELEE, BERSERK, FIRE_CD, WEB_CD, DASH_CD }

    public record Node(Stat stat, String name, int[] values, int[] costs) {
        public int maxRank() { return costs.length; }

        public String show(int rank) {
            int v = values[Math.min(rank, maxRank())];
            return switch (stat) {
                case HEALTH -> v + " серд.";
                case BERSERK -> "ниже " + v + " серд.";
                case FIRE_CD, WEB_CD, DASH_CD -> v + " с";
                default -> (v > 0 ? "+" : "") + v + "%";
            };
        }
    }

    public record Race(String id, String name, int tier, int health, int speed, int mining, int hunger, int melee,
                       List<Node> nodes) {
        public int value(Stat stat, List<Integer> ranks) {
            for (int i = 0; i < nodes.size(); i++) {
                Node node = nodes.get(i);
                if (node.stat() == stat) {
                    int rank = i < ranks.size() ? ranks.get(i) : 0;
                    return node.values()[Math.min(rank, node.maxRank())];
                }
            }
            return switch (stat) {
                case HEALTH -> health;
                case SPEED -> speed;
                case MINING -> mining;
                case HUNGER -> hunger;
                case MELEE -> melee;
                case BERSERK -> 4;
                case FIRE_CD -> 8;
                case WEB_CD -> 5;
                case DASH_CD -> 4;
            };
        }
    }

    public static final List<Race> ALL = new ArrayList<>();

    private static int[] v(int... values) { return values; }

    private static Node node(Stat stat, String name, int[] values, int... costs) {
        return new Node(stat, name, values, costs);
    }

    private static void race(String id, String name, int tier, int health, int speed, int mining, int hunger, int melee,
                             Node... nodes) {
        ALL.add(new Race(id, name, tier, health, speed, mining, hunger, melee, List.of(nodes)));
    }

    static {
        race("weak", "Слабак", 1, 8, -15, -15, 10, 0,
                node(Stat.SPEED, "Скорость", v(-15, -10, -5, 0), 5, 10, 15),
                node(Stat.MINING, "Добыча", v(-15, -10, -5, 0), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(10, 5, 0), 5, 10),
                node(Stat.HEALTH, "Сердечки", v(8, 9, 10), 5, 10));
        race("mouse", "Мышь", 1, 7, 10, -20, 20, 0,
                node(Stat.MINING, "Добыча", v(-20, -13, -7, 0), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(20, 13, 7, 0), 5, 10, 15),
                node(Stat.HEALTH, "Сердечки", v(7, 8, 9, 10), 5, 10, 15));
        race("lilliput", "Лилипут", 1, 8, -5, -15, 0, 0,
                node(Stat.SPEED, "Скорость", v(-5, 0), 5),
                node(Stat.MINING, "Добыча", v(-15, -10, -5, 0), 5, 10, 15),
                node(Stat.HEALTH, "Сердечки", v(8, 9, 10), 5, 10));

        race("bogatyr", "Богатырь", 2, 12, -15, 10, 15, 25,
                node(Stat.SPEED, "Скорость", v(-15, -10, -5, 0), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(15, 10, 5, 0), 5, 10, 15),
                node(Stat.HEALTH, "Сердечки", v(12, 13, 14), 10, 15),
                node(Stat.MELEE, "Урон", v(25, 30, 35), 10, 15));
        race("flash", "Флэш", 2, 8, 30, 10, 15, -15,
                node(Stat.HEALTH, "Сердечки", v(8, 9, 10), 5, 10),
                node(Stat.MELEE, "Урон", v(-15, -10, -5, 0), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(15, 10, 5, 0), 5, 10, 15),
                node(Stat.SPEED, "Скорость", v(30, 35), 15));
        race("player", "Обычный игрок", 2, 10, 0, 0, 0, 0,
                node(Stat.HEALTH, "Сердечки", v(10, 11, 12), 10, 15),
                node(Stat.MINING, "Добыча", v(0, 5, 10, 15), 5, 10, 15),
                node(Stat.MELEE, "Урон", v(0, 5, 10, 15), 5, 10, 15),
                node(Stat.SPEED, "Скорость", v(0, 5, 10), 5, 10));

        race("viking", "Викинг", 3, 14, -10, 15, 20, 40,
                node(Stat.SPEED, "Скорость", v(-10, -5, 0), 5, 10),
                node(Stat.HUNGER, "Расход сытости", v(20, 13, 7, 0), 5, 10, 15),
                node(Stat.HEALTH, "Сердечки", v(14, 15, 16), 10, 15),
                node(Stat.MINING, "Добыча", v(15, 20, 25, 30), 5, 10, 15),
                node(Stat.BERSERK, "Берсерк", v(4, 5), 15));
        race("mage", "Маг огня", 3, 8, 0, 0, 15, -20,
                node(Stat.MELEE, "Урон", v(-20, -13, -7, 0), 5, 10, 15),
                node(Stat.HEALTH, "Сердечки", v(8, 9, 10, 11), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(15, 10, 5, 0), 5, 10, 15),
                node(Stat.FIRE_CD, "Перезарядка фаербола", v(8, 7, 6, 5), 5, 10, 15));
        race("spider", "Человек-паук", 3, 9, 35, 10, 15, 5,
                node(Stat.HEALTH, "Сердечки", v(9, 10, 11, 12), 5, 10, 15),
                node(Stat.HUNGER, "Расход сытости", v(15, 10, 5, 0), 5, 10, 15),
                node(Stat.MELEE, "Урон", v(5, 10, 15), 5, 10),
                node(Stat.WEB_CD, "Паутина", v(5, 4, 3), 5, 10),
                node(Stat.DASH_CD, "Рывок", v(4, 3, 2), 5, 10));
    }

    public static int threshold(int tier) {
        return tier == 1 ? 35 : tier == 2 ? 75 : 95;
    }

    public static Race byId(String id) {
        for (Race race : ALL) if (race.id().equals(id)) return race;
        return null;
    }
}
