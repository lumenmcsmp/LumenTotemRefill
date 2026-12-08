package dev.lumenmc.totemrefill;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** Totems inside shulker boxes the player carries in the inventory or hotbar. The box keeps everything else. */
public final class ShulkerSource implements TotemSource {
    static boolean isShulker(ItemStack s) {
        return s.getCount() == 1 && s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
    }

    @Override
    public ItemStack takeOne(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack box = inv.getItem(i);
            if (!isShulker(box)) continue;
            ItemStack got = takeFrom(box);
            if (!got.isEmpty()) {
                inv.setChanged();
                return got;
            }
        }
        return ItemStack.EMPTY;
    }

    /** A working copy of the box's 27 slots. */
    static NonNullList<ItemStack> contents(ItemStack box) {
        ItemContainerContents c = box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        // at least 27, but never fewer slots than the component holds: writing back a shorter list would delete the extra items
        NonNullList<ItemStack> items = NonNullList.withSize(Math.max(27, c.size()), ItemStack.EMPTY);
        c.copyInto(items);
        return items;
    }

    /** Takes one totem out of a shulker box item; empty if it holds none. Package-visible so tests can use it. */
    static ItemStack takeFrom(ItemStack box) {
        NonNullList<ItemStack> items = contents(box);
        for (ItemStack s : items) {
            if (s.is(Items.TOTEM_OF_UNDYING)) {
                ItemStack one = s.split(1);
                box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
                return one;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public int count(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int n = 0;
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack box = inv.getItem(i);
            if (!isShulker(box)) continue;
            for (ItemStack s : contents(box)) {
                if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
            }
        }
        return n;
    }
}
