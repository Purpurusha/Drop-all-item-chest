package com.example.chestdumper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ChestDumper implements ClientModInitializer {
    private static final int[] SPEEDS = {2, 4, 9, 18, 27, 36, 45, 54};
    private int speedIndex = 0;

    private ScreenHandler target;
    private int nextSlot;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of("chestdumper", "main"));
        KeyBinding dumpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chestdumper.dump", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        KeyBinding speedKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Переключить скорость дропа", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenKeyboardEvents.afterKeyPress(screen).register((s, input) -> {
                if (dumpKey.matchesKey(input)) start(client);
                if (speedKey.matchesKey(input)) changeSpeed(client);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (dumpKey.matchesMouse(click)) start(client);
                if (speedKey.matchesMouse(click)) changeSpeed(client);
                return true;
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (speedKey.wasPressed()) changeSpeed(client);
            tick(client);
        });
    }

    private void changeSpeed(MinecraftClient client) {
        if (client.player == null) return;
        speedIndex = (speedIndex + 1) % SPEEDS.length;
        client.player.sendMessage(
                Text.literal("Дроп: " + SPEEDS[speedIndex] + " стаков за тик"), true);
    }

    private void start(MinecraftClient client) {
        if (client.player == null) return;
        ScreenHandler handler = client.player.currentScreenHandler;
        if (handler instanceof GenericContainerScreenHandler
                || handler instanceof ShulkerBoxScreenHandler) {
            target = handler;
            nextSlot = 0;
        }
    }

    private void tick(MinecraftClient client) {
        if (target == null) return;
        if (client.player == null || client.interactionManager == null
                || client.player.currentScreenHandler != target) {
            target = null;
            return;
        }
        int chestSize = target.slots.size() - 36;
        int done = 0;
        while (nextSlot < chestSize && done < SPEEDS[speedIndex]) {
            if (target.getSlot(nextSlot).hasStack()) {
                client.interactionManager.clickSlot(
                        target.syncId, nextSlot, 1, SlotActionType.THROW, client.player);
                done++;
            }
            nextSlot++;
        }
        if (nextSlot >= chestSize) target = null;
    }
}
