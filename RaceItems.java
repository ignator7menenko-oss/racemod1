package com.racemod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantments;

/** Лук и стрела мага огня. */
public final class RaceItems {
    private static final String TAG = "racemod_item";

    public static boolean isRaceItem(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(TAG);
    }

    private static ItemStack mark(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(TAG, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static void remove(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (isRaceItem(p.getInventory().getItem(i))) p.getInventory().setItem(i, ItemStack.EMPTY);
        }
        if (isRaceItem(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
    }

    public static void ensure(ServerPlayer p) {
        boolean bow = isRaceItem(p.containerMenu.getCarried()) && p.containerMenu.getCarried().is(Items.BOW);
        boolean arrow = p.containerMenu.getCarried().is(Items.ARROW);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.BOW) && isRaceItem(s)) bow = true;
            if (s.is(Items.ARROW)) arrow = true;
        }
        if (!bow) {
            var enchantments = p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            ItemStack stack = mark(new ItemStack(Items.BOW));
            stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            stack.enchant(enchantments.getOrThrow(Enchantments.INFINITY), 1);
            stack.enchant(enchantments.getOrThrow(Enchantments.FLAME), 1);
            p.getInventory().add(stack);
        }
        // Для "Бесконечности" нужна хотя бы одна стрела
        if (!arrow) p.getInventory().add(mark(new ItemStack(Items.ARROW)));
    }
}
