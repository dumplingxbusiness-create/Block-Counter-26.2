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
    public Map<String, Integer> counts = new HashMap<>();

    public transient boolean dirty = false;

    public int countOf(String id) {
        return counts.getOrDefault(id, 0);
    }

    public void increment(String id) {
        counts.merge(id, 1, Integer::sum);
        dirty = true;
    }

    public static void load() {
        // (counts is now used as reset offsets)
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) {
                        if (c.counts == null) c.counts = new HashMap<>();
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
