package com.racemod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Считает прогресс заданий по обычной статистике игры и инвентарю. */
public final class QuestTracker {

    private static int stat(ServerPlayer p, Stat<?> s) { return p.getStats().getValue(s); }

    private static int killed(ServerPlayer p, EntityType<?>... types) {
        int sum = 0;
        for (EntityType<?> t : types) sum += stat(p, Stats.ENTITY_KILLED.get(t));
        return sum;
    }

    private static int mined(ServerPlayer p, Block... blocks) {
        int sum = 0;
        for (Block b : blocks) sum += stat(p, Stats.BLOCK_MINED.get(b));
        return sum;
    }

    private static int looted(ServerPlayer p, Item item) {
        return stat(p, Stats.ITEM_PICKED_UP.get(item)) - stat(p, Stats.ITEM_DROPPED.get(item));
    }

    private static int count(ServerPlayer p, Item item) {
        int sum = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) sum += s.getCount();
        }
        return sum;
    }

    private static int owned(ServerPlayer p, Item... items) {
        int sum = 0;
        for (Item item : items) if (count(p, item) > 0) sum++;
        return sum;
    }

    /** Значение "за все время". Для накопительных заданий из него вычитается стартовое. */
    private static int raw(ServerPlayer p, PlayerData d, String id) {
        return switch (id) {
            case "logs" -> {
                int sum = 0;
                for (Block b : BuiltInRegistries.BLOCK)
                    if (b.defaultBlockState().is(BlockTags.LOGS)) sum += mined(p, b);
                yield sum;
            }
            case "stone" -> {
                int sum = 0;
                for (Block b : BuiltInRegistries.BLOCK)
                    if (b.defaultBlockState().is(BlockTags.BASE_STONE_OVERWORLD)) sum += mined(p, b);
                yield sum;
            }
            case "eat" -> {
                int sum = 0;
                for (Item item : BuiltInRegistries.ITEM)
                    if (item.components().has(DataComponents.FOOD)) sum += stat(p, Stats.ITEM_USED.get(item));
                yield sum;
            }
            case "monsters" -> {
                int sum = 0;
                for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE)
                    if (t.getCategory() == MobCategory.MONSTER) sum += killed(p, t);
                yield sum;
            }
            case "pickaxe" -> stat(p, Stats.ITEM_CRAFTED.get(Items.STONE_PICKAXE));
            case "zombies" -> killed(p, EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.ZOMBIE_VILLAGER);
            case "skeletons" -> killed(p, EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED);
            case "iron" -> stat(p, Stats.ITEM_CRAFTED.get(Items.IRON_INGOT));
            case "wheat", "beacon" -> d.counters.getOrDefault(id, 0);
            case "walk1", "walk3" -> (stat(p, Stats.CUSTOM.get(Stats.WALK_ONE_CM))
                    + stat(p, Stats.CUSTOM.get(Stats.SPRINT_ONE_CM))
                    + stat(p, Stats.CUSTOM.get(Stats.CROUCH_ONE_CM))) / 100;
            case "diamonds3", "diamonds20" -> mined(p, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
            case "breed" -> stat(p, Stats.CUSTOM.get(Stats.ANIMALS_BRED));
            case "pearls" -> looted(p, Items.ENDER_PEARL);
            case "enchant" -> stat(p, Stats.CUSTOM.get(Stats.ENCHANT_ITEM));
            case "trade" -> stat(p, Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER));
            case "wither_skeletons" -> killed(p, EntityType.WITHER_SKELETON);
            case "blaze_rods" -> looted(p, Items.BLAZE_ROD);
            case "dragon" -> killed(p, EntityType.ENDER_DRAGON);
            case "netherite" -> stat(p, Stats.ITEM_CRAFTED.get(Items.NETHERITE_INGOT));
            case "elder" -> killed(p, EntityType.ELDER_GUARDIAN);
            case "raid" -> stat(p, Stats.CUSTOM.get(Stats.RAID_WIN));
            case "shulker" -> stat(p, Stats.ITEM_CRAFTED.get(Items.SHULKER_BOX));
            default -> 0;
        };
    }

    /** Задания "получить и иметь": проверяются по инвентарю и месту. Возвращает -1 для накопительных. */
    private static int current(ServerPlayer p, String id) {
        return switch (id) {
            case "iron_armor" -> owned(p, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
            case "diamond_armor" -> owned(p, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
            case "nether" -> p.level().dimension() == Level.NETHER ? 1 : 0;
            case "elytra" -> count(p, Items.ELYTRA);
            case "emeralds" -> count(p, Items.EMERALD);
            default -> -1;
        };
    }

    /** Запоминает стартовые значения нового уровня. */
    public static void start(ServerPlayer p, PlayerData d) {
        d.done.clear();
        d.baseline.clear();
        d.counters.clear();
        for (Quests.Quest q : Quests.of(d.tier))
            if (current(p, q.id()) < 0) d.baseline.put(q.id(), raw(p, d, q.id()));
    }

    public static int progress(ServerPlayer p, PlayerData d, Quests.Quest q) {
        if (d.done.contains(q.id())) return q.goal();
        if (d.race.isEmpty()) return 0;
        int value = current(p, q.id());
        if (value < 0) value = raw(p, d, q.id()) - d.baseline.getOrDefault(q.id(), 0);
        return Math.max(0, Math.min(value, q.goal()));
    }

    public static void update(ServerPlayer p, PlayerData d) {
        if (d.race.isEmpty()) return;
        for (Quests.Quest q : Quests.of(d.tier)) {
            if (!d.done.contains(q.id()) && progress(p, d, q) >= q.goal()) {
                d.done.add(q.id());
                RaceLogic.message(p, "Задание выполнено: " + q.name() + " (+" + q.op() + " ОП)", false);
            }
        }
        if (d.tier == 3 && !d.free && d.earned() >= 100) {
            d.free = true;
            RaceLogic.message(p, "Все задания выполнены! Теперь расы можно менять свободно.", false);
        }
    }
}
