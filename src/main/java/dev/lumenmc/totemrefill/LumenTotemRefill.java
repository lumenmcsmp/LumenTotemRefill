package dev.lumenmc.totemrefill;

import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LumenTotemRefill implements ModInitializer {
    public static final String MODID = "lumentotemrefill";
    private static final List<TotemSource> SOURCES = new CopyOnWriteArrayList<>();
    private static final InventorySource LOOSE = new InventorySource();
    private static final ShulkerSource BOXES = new ShulkerSource();

    @Override
    public void onInitialize() {
        SOURCES.add(LOOSE);
        SOURCES.add(BOXES);
        if (!Config.INSTANCE.looseFirst) {
            SOURCES.clear();
            SOURCES.add(BOXES);
            SOURCES.add(LOOSE);
        }
    }

    /** Lets another mod (a backpack) add somewhere to look for spare totems; it is asked after the built-in sources. */
    public static void register(TotemSource source) {
        SOURCES.add(source);
    }

    /**
     * Called right after a totem saved the player. If the offhand is now empty, moves the next totem there. Returns true when it did.
     */
    public static boolean refill(ServerPlayer player) {
        if (!Config.INSTANCE.enabled) return false;
        if (!player.getItemInHand(InteractionHand.OFF_HAND).isEmpty()) return false;
        for (TotemSource source : SOURCES) {
            ItemStack totem = source.takeOne(player);
            if (totem.isEmpty()) continue;
            player.setItemInHand(InteractionHand.OFF_HAND, totem);
            player.containerMenu.broadcastChanges();
            if (Config.INSTANCE.notify) {
                int left = 0;
                for (TotemSource s : SOURCES) left += s.count(player);
                player.sendSystemMessage(Component.literal(Lang.tr(player.clientInformation().language(), "lumentotemrefill.refilled", left)), true);
            }
            return true;
        }
        return false;
    }
}
