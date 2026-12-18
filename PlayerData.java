package com.racemod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Прогресс игрока. Сохраняется в мире и переживает смерть. */
public final class PlayerData {
    public int tier = 1;
    public String race = "";
    public int spent = 0;
    public boolean free = false;
    public final Map<String, Integer> ranks = new HashMap<>();
    public final Map<String, Integer> baseline = new HashMap<>();
    public final Map<String, Integer> counters = new HashMap<>();
    public final List<String> done = new ArrayList<>();

    private static final Codec<Map<String, Integer>> MAP = Codec.unboundedMap(Codec.STRING, Codec.INT);

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("tier").forGetter(d -> d.tier),
            Codec.STRING.fieldOf("race").forGetter(d -> d.race),
            Codec.INT.fieldOf("spent").forGetter(d -> d.spent),
            Codec.BOOL.fieldOf("free").forGetter(d -> d.free),
            MAP.fieldOf("ranks").forGetter(d -> d.ranks),
            MAP.fieldOf("baseline").forGetter(d -> d.baseline),
            MAP.fieldOf("counters").forGetter(d -> d.counters),
            Codec.STRING.listOf().fieldOf("done").forGetter(d -> d.done)
    ).apply(i, (tier, race, spent, free, ranks, baseline, counters, done) -> {
        PlayerData d = new PlayerData();
        d.tier = tier;
        d.race = race;
        d.spent = spent;
        d.free = free;
        d.ranks.putAll(ranks);
        d.baseline.putAll(baseline);
        d.counters.putAll(counters);
        d.done.addAll(done);
        return d;
    }));

    public List<Integer> ranksFor(Races.Race r) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < r.nodes().size(); i++) list.add(ranks.getOrDefault(r.id() + ":" + i, 0));
        return list;
    }

    public int earned() {
        int sum = 0;
        for (Quests.Quest q : Quests.of(tier)) if (done.contains(q.id())) sum += q.op();
        return sum;
    }
}
