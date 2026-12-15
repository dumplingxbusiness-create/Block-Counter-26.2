package com.example.blockcounter;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.Block;

/** Reads the vanilla "Times Used" statistic and adds placements made since the last sync. */
public class Tracker {
    private static String id = "";
    private static int lastV = 0;
    private static int pending = 0;
    private static int timer = 0;

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) return;
        Block b = HudRenderer.trackedBlock();
        String cur = BuiltInRegistries.BLOCK.getKey(b).toString();
        int v = mc.player.getStats().getValue(Stats.ITEM_USED, b.asItem());
        if (!cur.equals(id)) {
            id = cur;
            lastV = v;
            pending = 0;
        } else if (v != lastV) {
            lastV = v;
            pending = 0;
        }
        if (++timer >= 40) { // ask the server for fresh statistics every 2 seconds
            timer = 0;
            mc.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
        }
    }

    public static void onPlaced(String placedId) {
        Config.I.own.merge(placedId, 1, Integer::sum); // own counter counts every block
        Config.I.dirty = true;
        if (placedId.equals(id)) pending++;
    }

    /** The number shown on the panel for the given block. */
    public static int total(String blockId) {
        if (!Config.I.useServerStats) return Config.I.own.getOrDefault(blockId, 0);
        if (!blockId.equals(id)) return 0;
        return Math.max(0, lastV + pending); // vanilla statistic plus placements not yet synced
    }
}
