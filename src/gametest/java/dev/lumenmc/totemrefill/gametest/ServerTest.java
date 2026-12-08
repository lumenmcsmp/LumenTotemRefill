package dev.lumenmc.totemrefill.gametest;

import dev.lumenmc.totemrefill.Config;
import dev.lumenmc.totemrefill.LumenTotemRefill;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/** Headless server test (./gradlew runServerTest): a real lethal hit consumes a totem and the next one is moved to the offhand. */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumentotemrefill.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[ServerTest] " + (ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void tick(MinecraftServer server) {
        if (++ticks < 40) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            failed = true;
        }
        System.out.println("[ServerTest] " + (failed ? "FAILED" : "ALL OK"));
        server.halt(false);
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private static ItemStack boxWith(ItemStack... items) {
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(items)));
        return box;
    }

    private static int inBox(ItemStack box, net.minecraft.world.item.Item item) {
        ItemContainerContents c = box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(Math.max(27, c.size()), ItemStack.EMPTY);
        c.copyInto(items);
        int n = 0;
        for (ItemStack s : items) if (s.is(item)) n += s.getCount();
        return n;
    }

    private static int totems(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
            else n += inBox(s, Items.TOTEM_OF_UNDYING);
        }
        return n;
    }

    /**
     * Fabric's FakePlayer is invulnerable, so a real hit is refused. This calls the same method vanilla calls when a hit would kill the
     * player (checkTotemDeathProtection), so the totem is consumed and the mixin runs exactly as in a real death.
     */
    private static boolean lethalHit(ServerLevel level, ServerPlayer p) {
        try {
            java.lang.reflect.Method m = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("checkTotemDeathProtection", net.minecraft.world.damagesource.DamageSource.class);
            m.setAccessible(true);
            return (boolean) m.invoke(p, level.damageSources().generic());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void run(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        ServerPlayer p = FakePlayer.get(level);
        Inventory inv = p.getInventory();
        Config.INSTANCE.enabled = true;
        Config.INSTANCE.notify = false;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        System.out.println("[ServerTest] INFO gamemode=" + p.gameMode.getGameModeForPlayer() + " infinite=" + p.hasInfiniteMaterials());

        // 1) a loose totem in the inventory replaces the used one in the offhand
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        inv.setItem(10, new ItemStack(Items.TOTEM_OF_UNDYING));
        boolean saved = lethalHit(level, p);
        check(saved, "the first totem saved the player");
        check(p.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING), "offhand refilled with a loose totem");
        check(inv.getItem(10).isEmpty(), "the loose totem left its slot");
        check(totems(p) == 1, "exactly one totem left (the one in the offhand), got " + totems(p));

        // 2) nothing else to use: the offhand stays empty after the last totem
        p.setHealth(20f);
        lethalHit(level, p);
        check(p.getItemInHand(InteractionHand.OFF_HAND).isEmpty(), "offhand empty when there are no spare totems");
        check(totems(p) == 0, "no totems left");

        // 3) a totem inside a shulker box in the inventory; the box keeps its other items
        p.setHealth(20f);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        inv.setItem(12, boxWith(new ItemStack(Items.DIRT, 5), new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.TOTEM_OF_UNDYING)));
        lethalHit(level, p);
        check(p.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING), "offhand refilled from a shulker box");
        ItemStack box = inv.getItem(12);
        check(inBox(box, Items.DIRT) == 5, "the shulker box kept its dirt");
        check(totems(p) == 2, "one totem in the offhand and one still in the box, got " + totems(p));

        // 4) disabled: nothing is moved
        p.setHealth(20f);
        Config.INSTANCE.enabled = false;
        lethalHit(level, p);
        check(p.getItemInHand(InteractionHand.OFF_HAND).isEmpty(), "disabled: the offhand stays empty");
        check(totems(p) == 1, "disabled: the spare totem stays in the box, got " + totems(p));
        Config.INSTANCE.enabled = true;

        // 4b) a broken config is not overwritten
        java.nio.file.Path cfg = java.nio.file.Files.createTempFile("lumentotemrefill", ".json");
        java.nio.file.Files.writeString(cfg, "{ \"enabled\": fals");
        boolean[] broken = {false};
        dev.lumenmc.totemrefill.ConfigReader.read(cfg, broken);
        check(broken[0] && java.nio.file.Files.readString(cfg).equals("{ \"enabled\": fals"), "broken config is flagged so it is never overwritten");
        java.nio.file.Files.delete(cfg);

        // 4c) built-in order follows looseFirst without touching the other mods' sources
        int[] order = {0, 0};
        LumenTotemRefill.register(new dev.lumenmc.totemrefill.TotemSource() {
            public ItemStack takeOne(ServerPlayer player) { return ItemStack.EMPTY; }
            public int count(ServerPlayer player) { return 0; }
        });
        Config.INSTANCE.looseFirst = false;
        p.setHealth(20f);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        inv.setItem(10, new ItemStack(Items.TOTEM_OF_UNDYING));
        inv.setItem(12, boxWith(new ItemStack(Items.TOTEM_OF_UNDYING)));
        check(LumenTotemRefill.refill(p) && inv.getItem(10).is(Items.TOTEM_OF_UNDYING) && inBox(inv.getItem(12), Items.TOTEM_OF_UNDYING) == 0,
                "looseFirst=false uses the shulker box first");
        Config.INSTANCE.looseFirst = true;
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        inv.setItem(10, ItemStack.EMPTY);
        inv.setItem(12, ItemStack.EMPTY);

        // 4d) a source that throws neither stops the refill nor escapes; duplicates are ignored
        dev.lumenmc.totemrefill.TotemSource boom = new dev.lumenmc.totemrefill.TotemSource() {
            public ItemStack takeOne(ServerPlayer player) { throw new IllegalStateException("broken backpack"); }
            public int count(ServerPlayer player) { throw new IllegalStateException("broken backpack"); }
        };
        LumenTotemRefill.register(boom);
        LumenTotemRefill.register(boom);
        inv.setItem(11, new ItemStack(Items.TOTEM_OF_UNDYING));
        Config.INSTANCE.notify = true;
        boolean ok = LumenTotemRefill.refill(p);
        Config.INSTANCE.notify = false;
        check(ok && p.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING), "a throwing source does not break the refill");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        check(!LumenTotemRefill.refill(p), "with only a throwing source left, refill returns false without throwing");
        LumenTotemRefill.unregister(boom);

        // 4e) shulker box slot positions and items beyond slot 27 survive taking a totem
        java.util.List<ItemStack> wide = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) wide.add(ItemStack.EMPTY);
        wide.set(3, new ItemStack(Items.TOTEM_OF_UNDYING));
        wide.set(29, new ItemStack(Items.DIAMOND, 7));
        ItemStack wbox = new ItemStack(Items.SHULKER_BOX);
        wbox.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(wide));
        inv.setItem(13, wbox);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        check(LumenTotemRefill.refill(p), "totem taken from an oversized box");
        check(inBox(wbox, Items.DIAMOND) == 7, "items beyond slot 27 are not deleted from the box");
        inv.setItem(13, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        // 5) extra sources (a backpack) are asked after the built-in ones
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        inv.setItem(12, ItemStack.EMPTY);
        boolean[] asked = {false};
        LumenTotemRefill.register(new dev.lumenmc.totemrefill.TotemSource() {
            @Override
            public ItemStack takeOne(ServerPlayer player) {
                asked[0] = true;
                return new ItemStack(Items.TOTEM_OF_UNDYING);
            }

            @Override
            public int count(ServerPlayer player) {
                return 0;
            }
        });
        check(LumenTotemRefill.refill(p) && asked[0], "a registered source supplies the totem when the built-in ones have none");
        check(p.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING), "the extra source's totem went to the offhand");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        check(!LumenTotemRefill.refill(p), "a non-empty offhand is never replaced");
    }
}
