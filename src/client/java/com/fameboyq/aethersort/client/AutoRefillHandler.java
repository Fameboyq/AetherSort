package com.fameboyq.aethersort.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AutoRefillHandler {
    private int lastSelectedSlot = -1;
    private Item lastHeldItem = null;
    private int lastHeldCount = 0;

    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        MultiPlayerGameMode gameMode = mc.gameMode;
        if (player == null || gameMode == null || !SortConfig.get().autoRefill) {
            reset();
            return;
        }
        if (mc.gui.screen() != null || player.isCreative() || player.isSpectator()) {
            snapshot(player);
            return;
        }

        Inventory inv = player.getInventory();
        int selected = inv.getSelectedSlot();
        ItemStack current = inv.getSelectedItem();

        if (selected == lastSelectedSlot && lastHeldItem != null && lastHeldCount > 0 && current.isEmpty()) {
            // Held item just ran out or broke — search main inventory (slots 9..35) for a replacement
            for (int invSlot = 9; invSlot < 36; invSlot++) {
                ItemStack candidate = inv.getItem(invSlot);
                if (!candidate.isEmpty() && candidate.getItem() == lastHeldItem) {
                    // In InventoryMenu, main inventory slots 9..35 map directly to menu slot indices 9..35
                    int containerId = player.inventoryMenu.containerId;
                    gameMode.handleContainerInput(containerId, invSlot, selected, ContainerInput.SWAP, player);
                    break;
                }
            }
        }

        snapshot(player);
    }

    private void snapshot(LocalPlayer player) {
        Inventory inv = player.getInventory();
        lastSelectedSlot = inv.getSelectedSlot();
        ItemStack cur = inv.getSelectedItem();
        if (cur.isEmpty()) {
            lastHeldItem = null;
            lastHeldCount = 0;
        } else {
            lastHeldItem = cur.getItem();
            lastHeldCount = cur.getCount();
        }
    }

    private void reset() {
        lastSelectedSlot = -1;
        lastHeldItem = null;
        lastHeldCount = 0;
    }
}
