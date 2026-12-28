package com.example.blockcounter;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class HudRenderer {
    public static final int W = 120;
    public static final int H = 34;

    public static Block trackedBlock() {
        Identifier id = Identifier.tryParse(Config.I.trackedBlock);
        if (id == null || !Registries.BLOCK.containsId(id)) return net.minecraft.block.Blocks.OBSIDIAN;
        return Registries.BLOCK.get(id);
    }

    /** Keeps the panel fully on screen. */
    public static void clamp(int screenW, int screenH) {
        Config.I.x = Math.max(0, Math.min(Config.I.x, screenW - W));
        Config.I.y = Math.max(0, Math.min(Config.I.y, screenH - H));
    }

    public static void draw(DrawContext ctx, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        clamp(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
        int x = Config.I.x, y = Config.I.y;

        Block block = trackedBlock();
        String id = Registries.BLOCK.getId(block).toString();

        ctx.fill(x, y, x + W, y + H, 0xAA000000);
        int border = editing ? 0xFFFFFFFF : 0x66FFFFFF;
        ctx.fill(x, y, x + W, y + 1, border);
        ctx.fill(x, y + H - 1, x + W, y + H, border);
        ctx.fill(x, y + 1, x + 1, y + H - 1, border);
        ctx.fill(x + W - 1, y + 1, x + W, y + H - 1, border);

        ctx.drawItem(new ItemStack(block.asItem()), x + 6, y + 9);

        String name = block.getName().getString();
        if (mc.textRenderer.getWidth(name) > W - 34) {
            name = mc.textRenderer.trimToWidth(name, W - 40) + "…";
        }
        ctx.drawText(mc.textRenderer, name, x + 28, y + 6, 0xFFFFFFFF, true);
        ctx.drawText(mc.textRenderer, (Config.I.useServerStats ? "Placed: " : "Counted: ") + Tracker.total(id), x + 28, y + 19, 0xFF55FF55, true);
    }
}
