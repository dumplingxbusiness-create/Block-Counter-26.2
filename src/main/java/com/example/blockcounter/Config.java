package com.example.blockcounter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("blockcounter.json");

    public static Config I = new Config();

    public String trackedBlock = "minecraft:obsidian"; // default
    public int x = 6;
    public int y = 6;
    public boolean visible = true;
    public boolean useServerStats = true;   // true = vanilla statistic, false = own resettable counter
    public Map<String, Integer> own = new HashMap<>(); // own counter per block

    public transient boolean dirty = false;

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) {
                        if (c.own == null) c.own = new HashMap<>();
                        if (c.trackedBlock == null) c.trackedBlock = "minecraft:obsidian";
                        I = c;
                    }
                }
            }
        } catch (Exception e) {
            BlockCounterMod.LOG.error("Could not load config", e);
        }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(FILE)) {
            GSON.toJson(I, w);
            I.dirty = false;
        } catch (Exception e) {
            BlockCounterMod.LOG.error("Could not save config", e);
        }
    }
}
