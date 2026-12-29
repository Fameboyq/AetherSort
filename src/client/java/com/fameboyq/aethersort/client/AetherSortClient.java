package com.fameboyq.aethersort.client;

import com.fameboyq.aethersort.client.SortConfig.SortMode;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AetherSortClient implements ClientModInitializer {
    public static final String MOD_ID = "aethersort";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static KeyMapping sortKey;
    private static KeyMapping toggleRefillKey;
    private final AutoRefillHandler autoRefill = new AutoRefillHandler();

    @Override
    public void onInitializeClient() {
        SortConfig.get();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "general")
        );

        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aethersort.sort",
                InputConstants.KEY_R,
                category
        ));

        toggleRefillKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aethersort.refill",
                InputConstants.KEY_F7,
                category
        ));

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
                return;
            }
            ScreenKeyboardEvents.afterKeyPress(screen).register((scr, keyEvent) -> {
                if (sortKey.matches(keyEvent)) {
                    InventorySorter.sortActiveScreen(client, containerScreen);
                }
            });
            ScreenMouseEvents.afterMouseClick(screen).register((scr, mouseEvent, isDoubleClick) -> {
                if (SortConfig.get().middleClickSort && mouseEvent.button() == 2) {
                    InventorySorter.sortActiveScreen(client, containerScreen);
                    return true;
                }
                return false;
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            autoRefill.tick(client);
            while (toggleRefillKey.consumeClick()) {
                SortConfig cfg = SortConfig.get();
                cfg.autoRefill = !cfg.autoRefill;
                cfg.save();
                if (client.player != null) {
                    client.player.sendSystemMessage(Component.literal(
                            cfg.autoRefill ? "§a[AetherSort]§r Auto-Refill: §aON" : "§7[AetherSort]§r Auto-Refill: §cOFF"
                    ));
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("sort")
                        .then(ClientCommands.literal("mode")
                                .then(ClientCommands.literal("name").executes(ctx -> setMode(ctx.getSource(), SortMode.NAME)))
                                .then(ClientCommands.literal("id").executes(ctx -> setMode(ctx.getSource(), SortMode.ID)))
                                .then(ClientCommands.literal("count").executes(ctx -> setMode(ctx.getSource(), SortMode.COUNT))))
                        .then(ClientCommands.literal("refill").executes(ctx -> {
                            SortConfig cfg = SortConfig.get();
                            cfg.autoRefill = !cfg.autoRefill;
                            cfg.save();
                            ctx.getSource().sendFeedback(Component.literal(
                                    cfg.autoRefill ? "§a[AetherSort]§r Auto-Refill enabled." : "§7[AetherSort]§r Auto-Refill disabled."
                            ));
                            return 1;
                        }))
                )
        );

        LOGGER.info("AetherSort initialized for Minecraft 26.3");
    }

    private static int setMode(
            net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src,
            SortMode mode
    ) {
        SortConfig cfg = SortConfig.get();
        cfg.sortMode = mode;
        cfg.save();
        src.sendFeedback(Component.literal("§a[AetherSort]§r Sort mode set to §f" + mode.name()));
        return 1;
    }
}
