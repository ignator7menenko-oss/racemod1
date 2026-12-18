package com.racemod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.racemod.Net;
import com.racemod.RaceMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class RaceModClient implements ClientModInitializer {
    static Net.State state = null;

    static void send(int kind, int index) {
        ClientPlayNetworking.send(new Net.Action(kind, index));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(RaceMod.id("keys"));
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_K, category);
        KeyMapping fireball = key("fireball", GLFW.GLFW_KEY_R, category);
        KeyMapping web = key("web", GLFW.GLFW_KEY_G, category);
        KeyMapping dash = key("dash", GLFW.GLFW_KEY_V, category);

        ClientPlayNetworking.registerGlobalReceiver(Net.State.TYPE, (payload, context) -> {
            state = payload;
            if (context.client().screen instanceof RaceScreen screen) screen.refresh();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (menu.consumeClick()) {
                state = null;
                client.setScreen(new RaceScreen());
                send(Net.SYNC, 0);
            }
            while (fireball.consumeClick()) send(Net.FIREBALL, 0);
            while (web.consumeClick()) send(Net.WEB, 0);
            while (dash.consumeClick()) send(Net.DASH, 0);
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.racemod." + name, InputConstants.Type.KEYSYM, code, category));
    }
}
