package dev.lumenmc.totemrefill;

import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LumenTotemRefill implements ModInitializer {
    public static final String MODID = "lumentotemrefill";
    private static final Logger LOGGER = LoggerFactory.getLogger(MODID);
    /** Sources added by other mods, asked after the built-in ones. Never cleared by this mod. */
    private static final CopyOnWriteArrayList<TotemSource> EXTRA = new CopyOnWriteArrayList<>();
    private static final InventorySource LOOSE = new InventorySource();
    private static final ShulkerSource BOXES = new ShulkerSource();

    @Override
    public void onInitialize() {
        // Nothing to set up: the built-in order is read from the config each time, and sources registered by other mods
        // (possibly before this initializer ran) are kept.
    }

    /**
     * Lets another mod (a backpack) add somewhere to look for spare totems; it is asked after the built-in sources, in registration order.
     * Registering the same instance twice is ignored. Mods that register on every server start (SERVER_STARTING) should call
     * {@link #unregister} when the server stops, or register one long-lived instance.
     */
    public static void register(TotemSource source) {
        if (source != null) EXTRA.addIfAbsent(source);
    }

    public static void unregister(TotemSource source) {
        EXTRA.remove(source);
    }

    /** Built-in sources in the configured order, then the other mods' sources. */
    static List<TotemSource> sources() {
        List<TotemSource> out = new ArrayList<>(2 + EXTRA.size());
        if (Config.INSTANCE.looseFirst) {
            out.add(LOOSE);
            out.add(BOXES);
        } else {
            out.add(BOXES);
            out.add(LOOSE);
        }
        out.addAll(EXTRA);
        return out;
    }

    /**
     * Called right after a totem saved the player. If the offhand is now empty, moves the next totem there. Returns true when it did.
     * A source that throws is logged and skipped: it can neither stop the refill from the other sources nor crash the tick.
     */
    public static boolean refill(ServerPlayer player) {
        if (!Config.INSTANCE.enabled) return false;
        if (!player.getItemInHand(InteractionHand.OFF_HAND).isEmpty()) return false;
        List<TotemSource> sources = sources();
        for (TotemSource source : sources) {
            ItemStack totem;
            try {
                totem = source.takeOne(player);
            } catch (Throwable t) {
                LOGGER.error("Totem source {} failed in takeOne, skipping it", source.getClass().getName(), t);
                continue;
            }
            if (totem == null || totem.isEmpty()) continue;
            player.setItemInHand(InteractionHand.OFF_HAND, totem);
            try {
                player.containerMenu.broadcastChanges();
                if (Config.INSTANCE.notify) {
                    int left = 0;
                    for (TotemSource s : sources) {
                        try {
                            left += Math.max(0, s.count(player));
                        } catch (Throwable t) {
                            LOGGER.error("Totem source {} failed in count, not counting it", s.getClass().getName(), t);
                        }
                    }
                    player.sendSystemMessage(Component.literal(Lang.tr(player.clientInformation().language(), "lumentotemrefill.refilled", left)), true);
                }
            } catch (RuntimeException e) {
                LOGGER.error("Could not tell {} about the refill", player.getGameProfile().name(), e);
            }
            return true;
        }
        return false;
    }
}
