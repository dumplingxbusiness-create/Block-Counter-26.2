package com.example.blockcounter;

import net.minecraft.world.level.block.Block;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BlockCounterScreen extends Screen {
    private record Entry(Block block, String id, String name, String lower) {}

    private static List<Entry> ALL = null;
    private static final int ROW_H = 18, ROWS = 6, LIST_W = 200;

    private EditBox search;
    private Button blockBtn, modeBtn, resetBtn, hudBtn, doneBtn;
    private boolean open = false;
    private String query = "";
    private int scroll = 0;
    private List<Entry> filtered = new ArrayList<>();
    private boolean dragging = false;
    private int dragOffX, dragOffY;

    public BlockCounterScreen() {
        super(Component.literal("Block Counter"));
    }

    private static List<Entry> all() {
        if (ALL == null) {
            List<Entry> l = new ArrayList<>();
            for (Block b : BuiltInRegistries.BLOCK) {
                if (b.asItem() == Items.AIR) continue; // blocks you can't hold/place
                String id = BuiltInRegistries.BLOCK.getKey(b).toString();
                String name = b.getName().getString();
                l.add(new Entry(b, id, name, (name + " " + id).toLowerCase(Locale.ROOT)));
            }
            l.sort(Comparator.comparing(Entry::name));
            ALL = l;
        }
        return ALL;
    }

    private int topY() {
        return Math.max(24, this.height / 2 - 70);
    }

    private String fit(String s, int maxW) {
        while (s.length() > 1 && this.font.width(s) > maxW) s = s.substring(0, s.length() - 1);
        return s;
    }

    private Component blockLabel() {
        return Component.literal(fit("Block: " + HudRenderer.trackedBlock().getName().getString(), 188));
    }

    private Component modeLabel() {
        return Component.literal("Counter: " + (Config.I.useServerStats ? "Server statistic" : "My own count"));
    }

    private Component hudLabel() {
        return Component.literal("HUD: " + (Config.I.visible ? "Shown" : "Hidden"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = topY();

        blockBtn = addRenderableWidget(Button.builder(blockLabel(), b -> setOpen(!open))
                .bounds(cx - 100, top + 14, 200, 20).build());

        if (open) {
            // dropdown open: show only the search box (the list is drawn in extractRenderState)
            search = new EditBox(this.font, cx - 100, top + 38, 200, 18, Component.literal("Search"));
            search.setMaxLength(50);
            search.setValue(query);
            search.setResponder(s -> {
                query = s;
                refilter();
            });
            addRenderableWidget(search);
        } else {
            search = null;

            modeBtn = addRenderableWidget(Button.builder(modeLabel(), b -> {
                Config.I.useServerStats = !Config.I.useServerStats;
                Config.I.dirty = true;
                b.setMessage(modeLabel());
                resetBtn.active = !Config.I.useServerStats;
            }).bounds(cx - 100, top + 40, 200, 20).build());

            resetBtn = addRenderableWidget(Button.builder(Component.literal("Reset counter"), b -> {
                Config.I.own.put(Config.I.trackedBlock, 0);
                Config.I.dirty = true;
            }).bounds(cx - 100, top + 66, 98, 20).build());
            resetBtn.active = !Config.I.useServerStats;

            hudBtn = addRenderableWidget(Button.builder(hudLabel(), b -> {
                Config.I.visible = !Config.I.visible;
                b.setMessage(hudLabel());
                Config.I.dirty = true;
            }).bounds(cx + 2, top + 66, 98, 20).build());

            doneBtn = addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                    .bounds(cx - 50, top + 92, 100, 20).build());
        }

        refilter();
    }

    private void setOpen(boolean o) {
        open = o;
        if (o) query = "";
        rebuildWidgets(); // re-runs init() with the new state
        if (o && search != null) setFocused(search);
    }

    private void refilter() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (Entry e : all()) {
            if (q.isEmpty() || e.lower().contains(q)) out.add(e);
        }
        filtered = out;
        scroll = 0;
    }

    private void select(Entry e) {
        Config.I.trackedBlock = e.id();
        Config.I.dirty = true;
        setOpen(false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        super.extractRenderState(ctx); // draws background and widgets
        int mouseX = (int) ctx.mouseX();
        int mouseY = (int) ctx.mouseY();

        int cx = this.width / 2;
        int top = topY();
        ctx.text(this.font, "Block Counter", cx - this.font.width("Block Counter") / 2, top - 10, 0xFFFFFFFF, true);

        HudRenderer.draw(ctx, true); // panel is always shown while editing

        if (!open) {
            ctx.text(this.font, "Drag the panel to move it", cx - this.font.width("Drag the panel to move it") / 2, top + 120, 0xFFFFFF55, true);
            String note = Config.I.useServerStats ? "Server statistic can't be reset - switch to My own count"
                    : "My own count starts at 0 and can be reset";
            ctx.text(this.font, note, cx - this.font.width(note) / 2, top + 132, 0xFFAAAAAA, true);
            return;
        }

        int lx = cx - 100, ly = top + 58;
        ctx.fill(lx - 1, ly - 1, lx + LIST_W + 1, ly + ROWS * ROW_H + 1, 0xFFFFFFFF);
        ctx.fill(lx, ly, lx + LIST_W, ly + ROWS * ROW_H, 0xF0101010);

        if (filtered.isEmpty()) {
            ctx.text(this.font, "No blocks found", lx + 6, ly + 6, 0xFFFF5555, true);
        }
        for (int r = 0; r < ROWS; r++) {
            int idx = scroll + r;
            if (idx >= filtered.size()) break;
            Entry e = filtered.get(idx);
            int ry = ly + r * ROW_H;
            boolean hover = mouseX >= lx && mouseX < lx + LIST_W - 6 && mouseY >= ry && mouseY < ry + ROW_H;
            if (hover) ctx.fill(lx, ry, lx + LIST_W - 6, ry + ROW_H, 0x66FFFFFF);
            ctx.item(new ItemStack(e.block().asItem()), lx + 2, ry + 1);
            int color = e.id().equals(Config.I.trackedBlock) ? 0xFF55FF55 : 0xFFFFFFFF;
            ctx.text(this.font, fit(e.name(), LIST_W - 32), lx + 22, ry + 5, color, true);
        }
        if (filtered.size() > ROWS) {
            int trackH = ROWS * ROW_H;
            int thumbH = Math.max(10, trackH * ROWS / filtered.size());
            int thumbY = ly + (trackH - thumbH) * scroll / (filtered.size() - ROWS);
            ctx.fill(lx + LIST_W - 4, ly, lx + LIST_W - 1, ly + trackH, 0xFF333333);
            ctx.fill(lx + LIST_W - 4, thumbY, lx + LIST_W - 1, thumbY + thumbH, 0xFFAAAAAA);
        }
        ctx.text(this.font, filtered.size() + " blocks - scroll or type to search",
                lx, ly + ROWS * ROW_H + 4, 0xFFAAAAAA, true);
    }

    private boolean overPanel(double mx, double my) {
        return mx >= Config.I.x && mx <= Config.I.x + HudRenderer.W
                && my >= Config.I.y && my <= Config.I.y + HudRenderer.H;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (open) {
            double mx = click.x(), my = click.y();
            int lx = this.width / 2 - 100, ly = topY() + 58;
            if (click.button() == 0 && mx >= lx && mx < lx + LIST_W && my >= ly && my < ly + ROWS * ROW_H) {
                int idx = scroll + (int) ((my - ly) / ROW_H);
                if (idx < filtered.size()) select(filtered.get(idx));
                return true;
            }
            boolean handled = super.mouseClicked(click, doubled);
            if (!handled) setOpen(false);
            return true;
        }
        if (click.button() == 0 && overPanel(click.x(), click.y())) {
            dragging = true;
            dragOffX = (int) click.x() - Config.I.x;
            dragOffY = (int) click.y() - Config.I.y;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (open) {
            int max = Math.max(0, filtered.size() - ROWS);
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(verticalAmount) * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (dragging) {
            Config.I.x = (int) click.x() - dragOffX;
            Config.I.y = (int) click.y() - dragOffY;
            HudRenderer.clamp(width, height);
            Config.I.dirty = true;
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (dragging && click.button() == 0) {
            dragging = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
