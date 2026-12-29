package com.fameboyq.aethersort.client;

import com.fameboyq.aethersort.client.SortConfig.SortMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class InventorySorter {
    private InventorySorter() {}

    public static void sortActiveScreen(Minecraft mc, AbstractContainerScreen<?> screen) {
        LocalPlayer player = mc.player;
        MultiPlayerGameMode gameMode = mc.gameMode;
        if (player == null || gameMode == null) return;

        AbstractContainerMenu menu = screen.getMenu();
        if (!menu.getCarried().isEmpty()) return;

        // Collect sortable slots: prefer open external container (chest/barrel/shulker) if present,
        // otherwise sort the player's 27 main inventory slots (preserving hotbar).
        List<Slot> externalSlots = new ArrayList<>();
        List<Slot> playerMainSlots = new ArrayList<>();

        for (Slot slot : menu.slots) {
            Container container = slot.container;
            if (container instanceof Inventory) {
                int invIdx = slot.getContainerSlot();
                if (invIdx >= 9 && invIdx < 36) {
                    playerMainSlots.add(slot);
                }
            } else if (slot.mayPickup(player)) {
                externalSlots.add(slot);
            }
        }

        List<Slot> target = externalSlots.size() >= 9 ? externalSlots : playerMainSlots;
        if (target.size() < 2) return;

        int containerId = menu.containerId;

        // Phase 1: Merge partial stacks of identical items
        for (int i = 0; i < target.size(); i++) {
            Slot dst = target.get(i);
            ItemStack dstStack = dst.getItem();
            if (dstStack.isEmpty() || dstStack.getCount() >= dstStack.getMaxStackSize()) continue;

            for (int j = i + 1; j < target.size(); j++) {
                Slot src = target.get(j);
                ItemStack srcStack = src.getItem();
                if (srcStack.isEmpty()) continue;
                if (ItemStack.isSameItemSameComponents(dstStack, srcStack)) {
                    click(gameMode, containerId, src.index, player);
                    click(gameMode, containerId, dst.index, player);
                    if (!menu.getCarried().isEmpty()) {
                        click(gameMode, containerId, src.index, player);
                    }
                    dstStack = dst.getItem();
                    if (dstStack.getCount() >= dstStack.getMaxStackSize()) break;
                }
            }
        }

        // Phase 2: Selection sort slots in place using clean vanilla PICKUP swaps
        Comparator<ItemStack> comparator = buildComparator(SortConfig.get().sortMode);
        for (int i = 0; i < target.size() - 1; i++) {
            int best = i;
            ItemStack bestStack = target.get(i).getItem();

            for (int j = i + 1; j < target.size(); j++) {
                ItemStack candidate = target.get(j).getItem();
                if (compareNullable(candidate, bestStack, comparator) < 0) {
                    best = j;
                    bestStack = candidate;
                }
            }

            if (best != i && !bestStack.isEmpty()) {
                Slot a = target.get(i);
                Slot b = target.get(best);
                swapSlots(gameMode, menu, containerId, a.index, b.index, player);
            }
        }
    }

    private static void swapSlots(
            MultiPlayerGameMode gm,
            AbstractContainerMenu menu,
            int containerId,
            int slotA,
            int slotB,
            LocalPlayer player
    ) {
        click(gm, containerId, slotB, player);
        click(gm, containerId, slotA, player);
        if (!menu.getCarried().isEmpty()) {
            click(gm, containerId, slotB, player);
        }
    }

    private static void click(MultiPlayerGameMode gm, int containerId, int slotIndex, LocalPlayer player) {
        gm.handleContainerInput(containerId, slotIndex, 0, ContainerInput.PICKUP, player);
    }

    private static int compareNullable(ItemStack a, ItemStack b, Comparator<ItemStack> cmp) {
        if (a.isEmpty() && b.isEmpty()) return 0;
        if (a.isEmpty()) return 1;
        if (b.isEmpty()) return -1;
        return cmp.compare(a, b);
    }

    private static Comparator<ItemStack> buildComparator(SortMode mode) {
        return switch (mode) {
            case ID -> Comparator
                    .comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                    .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());
            case COUNT -> Comparator
                    .comparingInt(ItemStack::getCount).reversed()
                    .thenComparing(s -> s.getHoverName().getString().toLowerCase());
            case NAME -> Comparator
                    .comparing((ItemStack s) -> s.getHoverName().getString().toLowerCase())
                    .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());
        };
    }
}
