package com.example.blockcounter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlockCounterMod implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("blockcounter");
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("blockcounter", "main"));
    private static KeyBinding openKey;
    private int saveTimer = 0;

    @Override
    public void onInitializeClient() {
        Config.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.blockcounter.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY));

        HudElementRegistry.addLast(Identifier.of("blockcounter", "counter"), (ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.currentScreen instanceof BlockCounterScreen) return; // the screen draws it itself
            if (mc.options.hudHidden || !Config.I.visible) return;
            HudRenderer.draw(ctx, false);
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Tracker.tick(mc);
            while (openKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new BlockCounterScreen());
            }
            if (++saveTimer >= 200) {
                saveTimer = 0;
                if (Config.I.dirty) Config.save();
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
    }
}
