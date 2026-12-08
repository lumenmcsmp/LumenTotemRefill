package dev.lumenmc.totemrefill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Somewhere a player may carry spare totems. Other mods (a backpack, say) add theirs with {@link LumenTotemRefill#register}. Sources are
 * asked in registration order, so the first one is used up first.
 */
public interface TotemSource {
    /** Removes one totem from this source and returns it, or {@link ItemStack#EMPTY} if the player has none here. */
    ItemStack takeOne(ServerPlayer player);

    /** How many totems the player still has here (used for the "N left" message). */
    int count(ServerPlayer player);
}
