package com.example.blockcounter;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class BlockCounterScreen extends Screen {
    private EditBox field;
    private boolean dragging = false;
    private int dragOffX, dragOffY;
    private boolean validId = true;

    public BlockCounterScreen() {
        super(Component.literal("Block Counter"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 40;

        field = new EditBox(this.font, cx - 100, top + 14, 200, 20, Component.literal("Block ID"));
        field.setMaxLength(100);
        field.setValue(Config.I.trackedBlock);
        field.setResponder(s -> {
            String t = s.trim();
            if (!t.contains(":")) t = "minecraft:" + t;
            Identifier id = Identifier.tryParse(t);
            validId = id != null && BuiltInRegistries.BLOCK.containsKey(id);
            if (validId) {
                Config.I.trackedBlock = id.toString();
                Config.I.dirty = true;
            }
        });
        addRenderableWidget(field);

        addRenderableWidget(Button.builder(visibleLabel(), b -> {
            Config.I.visible = !Config.I.visible;
            b.setMessage(visibleLabel());
            Config.I.dirty = true;
        }).bounds(cx - 100, top + 42, 98, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Reset count"), b -> {
            Config.I.counts.put(Config.I.trackedBlock, Tracker.raw());
            Config.I.dirty = true;
        }).bounds(cx + 2, top + 42, 98, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - 50, top + 70, 100, 20).build());
    }

    private Component visibleLabel() {
        return Component.literal("HUD: " + (Config.I.visible ? "Shown" : "Hidden"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta); // draws background and widgets

        int cx = this.width / 2;
        int top = this.height / 2 - 40;
        String title = "Block Counter";
        g.text(this.font, title, cx - this.font.width(title) / 2, top - 10, 0xFFFFFFFF, true);
        g.text(this.font, "Block to track (e.g. minecraft:obsidian)", cx - 100, top + 3, 0xFFAAAAAA, true);
        if (!validId) {
            g.text(this.font, "Unknown block id", cx - 100, top + 96, 0xFFFF5555, true);
        }
        String hint = "Drag the panel to move it";
        g.text(this.font, hint, cx - this.font.width(hint) / 2, this.height - 20, 0xFFFFFF55, true);

        HudRenderer.draw(g, true); // always shown while editing
    }

    private boolean overPanel(double mx, double my) {
        return mx >= Config.I.x && mx <= Config.I.x + HudRenderer.W
                && my >= Config.I.y && my <= Config.I.y + HudRenderer.H;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overPanel(event.x(), event.y())) {
            dragging = true;
            dragOffX = (int) event.x() - Config.I.x;
            dragOffY = (int) event.y() - Config.I.y;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging) {
            Config.I.x = (int) event.x() - dragOffX;
            Config.I.y = (int) event.y() - dragOffY;
            HudRenderer.clamp(this.width, this.height);
            Config.I.dirty = true;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging && event.button() == 0) {
            dragging = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(event);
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
