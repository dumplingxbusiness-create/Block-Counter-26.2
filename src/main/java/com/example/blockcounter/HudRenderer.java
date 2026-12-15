package com.example.blockcounter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class HudRenderer {
    public static final int W = 120;
    public static final int H = 34;

    public static Block trackedBlock() {
        Identifier id = Identifier.tryParse(Config.I.trackedBlock);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) return Blocks.OBSIDIAN;
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    /** Keeps the panel fully on screen. */
    public static void clamp(int screenW, int screenH) {
        Config.I.x = Math.max(0, Math.min(Config.I.x, screenW - W));
        Config.I.y = Math.max(0, Math.min(Config.I.y, screenH - H));
    }

    public static void draw(GuiGraphicsExtractor g, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        clamp(g.guiWidth(), g.guiHeight());
        int x = Config.I.x, y = Config.I.y;

        Block block = trackedBlock();
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();

        g.fill(x, y, x + W, y + H, 0xAA000000);
        g.outline(x, y, W, H, editing ? 0xFFFFFFFF : 0x66FFFFFF);

        g.item(new ItemStack(block.asItem()), x + 6, y + 9);

        String name = block.getName().getString();
        while (name.length() > 1 && font.width(name) > W - 34) {
            name = name.substring(0, name.length() - 1);
        }
        g.text(font, name, x + 28, y + 6, 0xFFFFFFFF, true);
        g.text(font, (Config.I.useServerStats ? "Placed: " : "Counted: ") + Tracker.total(id), x + 28, y + 19, 0xFF55FF55, true);
    }
}
