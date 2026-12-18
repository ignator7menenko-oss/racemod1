package com.racemod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

import java.util.ArrayList;
import java.util.List;

public class RaceMod implements ModInitializer {
    public static final String MOD_ID = "racemod";

    public static final AttachmentType<PlayerData> DATA = AttachmentRegistry.create(id("player_data"),
            builder -> builder.persistent(PlayerData.CODEC).copyOnDeath());

    private static final List<Entity> DROPPED = new ArrayList<>();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void send(ServerPlayer player, Net.State state) {
        ServerPlayNetworking.send(player, state);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Net.Action.TYPE, Net.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.State.TYPE, Net.State.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE, (action, context) -> {
            ServerPlayer p = context.player();
            switch (action.kind()) {
                case Net.SYNC -> RaceLogic.sync(p);
                case Net.CHOOSE -> {
                    RaceLogic.choose(p, action.index());
                    RaceLogic.sync(p);
                }
                case Net.BUY -> {
                    RaceLogic.buy(p, action.index());
                    RaceLogic.sync(p);
                }
                case Net.FIREBALL -> Abilities.fireball(p);
                case Net.WEB -> Abilities.web(p);
                case Net.DASH -> Abilities.dash(p);
                default -> { }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DROPPED.forEach(Entity::discard);
            DROPPED.clear();
            int tick = server.getTickCount();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive()) continue;
                if (tick % 5 == 0) RaceLogic.apply(p);
                if (tick % 20 == 0) {
                    PlayerData d = RaceLogic.data(p);
                    QuestTracker.update(p, d);
                    if (d.race.equals("mage") && !p.isSpectator()) RaceItems.ensure(p);
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.getPlayer();
            RaceLogic.apply(p);
            if (RaceLogic.data(p).race.isEmpty()) RaceLogic.message(p, "Нажми K и выбери расу", false);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            RaceLogic.apply(newPlayer);
            if (!alive) newPlayer.setHealth(newPlayer.getMaxHealth());
        });

        // Перед смертью убираем лук мага: после возрождения он выдается заново
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer p) RaceItems.remove(p);
            return true;
        });

        // Маг огня не получает урона от своего фаербола и огня
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p) || !RaceLogic.data(p).race.equals("mage")) return true;
            boolean own = source.getEntity() == p
                    && (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.FIREBALL));
            return !own;
        });

        // Выброшенные предметы расы исчезают, чтобы луки не копились
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && RaceItems.isRaceItem(item.getItem())) DROPPED.add(entity);
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer p && state.is(Blocks.WHEAT)
                    && ((CropBlock) state.getBlock()).isMaxAge(state)) {
                RaceLogic.data(p).counters.merge("wheat", 1, Integer::sum);
            }
        });

        // Маяк считается, если под ним есть основание пирамиды
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player instanceof ServerPlayer p && world.getBlockState(hit.getBlockPos()).is(Blocks.BEACON)) {
                boolean base = true;
                for (int x = -1; x <= 1; x++)
                    for (int z = -1; z <= 1; z++)
                        base &= world.getBlockState(hit.getBlockPos().offset(x, -1, z)).is(BlockTags.BEACON_BASE_BLOCKS);
                if (base) RaceLogic.data(p).counters.put("beacon", 1);
            }
            return InteractionResult.PASS;
        });
    }
}
