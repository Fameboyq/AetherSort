package com.fameboyq.aethersort.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SortConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("aethersort");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("aethersort.json");

    private static SortConfig instance;

    public enum SortMode {
        NAME,
        ID,
        COUNT
    }

    public boolean autoRefill = true;
    public boolean middleClickSort = true;
    public SortMode sortMode = SortMode.NAME;

    public static SortConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static SortConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                SortConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), SortConfig.class);
                if (loaded != null) {
                    if (loaded.sortMode == null) loaded.sortMode = SortMode.NAME;
                    return loaded;
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to read aethersort.json, using defaults", e);
            }
        }
        SortConfig fresh = new SortConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            LOGGER.warn("Failed to save aethersort.json", e);
        }
    }
}
