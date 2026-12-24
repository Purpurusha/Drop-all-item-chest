package com.example.chestdumper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ChestDumper implements ClientModInitializer {
    // Сколько стаков выкидывать за тик (20 тиков = 1 сек).
    // 54 = весь двойной сундук мгновенно. Если сервер кикает, поставь 3-6.
    private static final int STACKS_PER_TICK = 9;

    private ScreenHandler target; // сундук, который сейчас чистим
    private int nextSlot;

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chestdumper.dump",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                KeyBinding.Category.create(Identifier.of("chestdumper", "main"))));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
                ScreenKeyboardEvents.afterKeyPress(screen).register((s, input) -> {
                    if (key.matchesKey(input) && client.player != null) {
                        ScreenHandler handler = client.player.currentScreenHandler;
                        if (handler instanceof GenericContainerScreenHandler
                                || handler instanceof ShulkerBoxScreenHandler) {
                            target = handler;
                            nextSlot = 0;
                        }
                    }
                }));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (target == null) return;
        // сундук закрыли - останавливаемся
        if (client.player == null || client.interactionManager == null
                || client.player.currentScreenHandler != target) {
            target = null;
            return;
        }
        int chestSize = target.slots.size() - 36; // без инвентаря игрока
        int done = 0;
        while (nextSlot < chestSize && done < STACKS_PER_TICK) {
            if (target.getSlot(nextSlot).hasStack()) {
                // button 1 = весь стак, как Ctrl+Q
                client.interactionManager.clickSlot(
                        target.syncId, nextSlot, 1, SlotActionType.THROW, client.player);
                done++;
            }
            nextSlot++;
        }
        if (nextSlot >= chestSize) target = null;
    }
}
