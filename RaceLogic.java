package com.racemod;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;

/** Выбор расы, покупка узлов и характеристики. */
public final class RaceLogic {

    public static PlayerData data(ServerPlayer p) {
        PlayerData d = p.getAttached(RaceMod.DATA);
        if (d == null) {
            d = new PlayerData();
            p.setAttached(RaceMod.DATA, d);
        }
        return d;
    }

    public static void message(ServerPlayer p, String text, boolean overlay) {
        p.displayClientMessage(Component.literal(text), overlay);
    }

    public static int value(ServerPlayer p, Races.Stat stat) {
        PlayerData d = data(p);
        Races.Race race = Races.byId(d.race);
        return race == null ? 0 : race.value(stat, d.ranksFor(race));
    }

    public static boolean canChoose(PlayerData d, Races.Race next) {
        if (next.id().equals(d.race)) return false;
        if (d.race.isEmpty()) return next.tier() == 1;
        if (d.free) return true;
        return d.tier < 3 && next.tier() == d.tier + 1 && d.spent >= Races.threshold(d.tier);
    }

    public static void choose(ServerPlayer p, int index) {
        if (index < 0 || index >= Races.ALL.size()) return;
        PlayerData d = data(p);
        Races.Race next = Races.ALL.get(index);
        if (!canChoose(d, next)) return;
        boolean first = d.race.isEmpty();
        boolean levelUp = !first && !d.free;
        d.race = next.id();
        if (levelUp) {
            d.tier = next.tier();
            d.spent = 0;
        }
        if (first || levelUp) QuestTracker.start(p, d);
        RaceItems.remove(p);
        apply(p);
        p.setHealth(p.getMaxHealth());
        message(p, "Твоя раса: " + next.name(), false);
    }

    public static void buy(ServerPlayer p, int index) {
        PlayerData d = data(p);
        Races.Race race = Races.byId(d.race);
        if (race == null || index < 0 || index >= race.nodes().size()) return;
        Races.Node node = race.nodes().get(index);
        String key = race.id() + ":" + index;
        int rank = d.ranks.getOrDefault(key, 0);
        if (rank >= node.maxRank()) return;
        int cost = node.costs()[rank];
        if (d.earned() - d.spent < cost) return;
        d.spent += cost;
        d.ranks.put(key, rank + 1);
        apply(p);
    }

    private static void set(ServerPlayer p, Holder<Attribute> attribute, String name, double amount,
                            AttributeModifier.Operation operation) {
        AttributeInstance instance = p.getAttribute(attribute);
        if (instance == null) return;
        Identifier id = RaceMod.id(name);
        AttributeModifier old = instance.getModifier(id);
        if (amount == 0) {
            if (old != null) instance.removeModifier(id);
        } else if (old == null || old.amount() != amount) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /** Приводит характеристики игрока в соответствие с расой. Вызывается постоянно, это дешево. */
    public static void apply(ServerPlayer p) {
        PlayerData d = data(p);
        Races.Race race = Races.byId(d.race);
        String id = d.race;
        double health = 0, speed = 0, mining = 0, melee = 0;
        if (race != null) {
            List<Integer> ranks = d.ranksFor(race);
            health = (race.value(Races.Stat.HEALTH, ranks) - 10) * 2;
            speed = race.value(Races.Stat.SPEED, ranks) / 100.0;
            mining = race.value(Races.Stat.MINING, ranks) / 100.0;
            melee = race.value(Races.Stat.MELEE, ranks) / 100.0;
            if (id.equals("viking") && p.getHealth() < race.value(Races.Stat.BERSERK, ranks) * 2) melee += 0.20;
        }
        var add = AttributeModifier.Operation.ADD_VALUE;
        var mul = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        set(p, Attributes.MAX_HEALTH, "health", health, add);
        set(p, Attributes.MOVEMENT_SPEED, "speed", speed, mul);
        set(p, Attributes.BLOCK_BREAK_SPEED, "mining", mining, mul);
        set(p, Attributes.ATTACK_DAMAGE, "melee", melee, mul);
        set(p, Attributes.KNOCKBACK_RESISTANCE, "knockback",
                id.equals("viking") ? 0.6 : id.equals("bogatyr") ? 0.5 : 0, add);
        set(p, Attributes.FALL_DAMAGE_MULTIPLIER, "fall",
                id.equals("spider") ? -0.9 : id.equals("flash") ? -0.5 : 0, mul);
        set(p, Attributes.SAFE_FALL_DISTANCE, "safe_fall", id.equals("spider") ? 3 : 0, add);
        set(p, Attributes.JUMP_STRENGTH, "jump", id.equals("spider") ? 0.4 : 0, mul);
        // Лилипут ростом 1,5 блока вместо 1,8
        set(p, Attributes.SCALE, "scale", id.equals("lilliput") ? 1.5 / 1.8 - 1 : 0, mul);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void sync(ServerPlayer p) {
        PlayerData d = data(p);
        Races.Race race = Races.byId(d.race);
        List<Integer> ranks = race == null ? List.of() : d.ranksFor(race);
        List<Integer> progress = new ArrayList<>();
        for (Quests.Quest q : Quests.of(d.tier)) progress.add(QuestTracker.progress(p, d, q));
        RaceMod.send(p, new Net.State(d.tier, d.race, d.earned(), d.spent, d.free, ranks, progress));
    }
}
