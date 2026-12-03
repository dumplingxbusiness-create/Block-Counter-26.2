package com.example.blockcounter;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlockCounterMod implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("blockcounter");
    private static KeyMapping openKey;
    private int saveTimer = 0;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("blockcounter", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.blockcounter.open", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("blockcounter", "counter"), (graphics, deltaTracker) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.gui.screen() instanceof BlockCounterScreen) return; // the screen draws it itself
                    if (mc.options.hideGui || !Config.I.visible) return;
                    HudRenderer.draw(graphics, false);
                });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Tracker.tick(mc);
            while (openKey.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new BlockCounterScreen());
            }
            if (++saveTimer >= 200) {
                saveTimer = 0;
                if (Config.I.dirty) Config.save();
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
    }
}
