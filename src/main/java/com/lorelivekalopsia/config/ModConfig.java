package com.lorelivekalopsia.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.lorelivekalopsia.LoreLivekalopsia;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int maxLives = 3;
    public int defaultLives = 3;
    public boolean sendToLimboOnZeroLives = true;

    public boolean logDeaths = true;
    public String deathWebhookUrl = "";

    public boolean hasLimboSet = false;
    public String limboDimension = "minecraft:overworld";
    public double limboX = 0.0;
    public double limboY = 100.0;
    public double limboZ = 0.0;
    public float limboYaw = 0.0f;
    public float limboPitch = 0.0f;

    private static ModConfig INSTANCE;

    public static File getConfigFile() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            if (configDir != null) {
                return configDir.resolve("lorelivekalopsia.json").toFile();
            }
        } catch (Throwable ignored) {
        }
        return new File("config/lorelivekalopsia.json");
    }

    public static ModConfig get() {
        if (INSTANCE == null) {
            load();
        }
        return INSTANCE;
    }

    public static void setInstance(ModConfig config) {
        INSTANCE = config;
    }

    public static void load() {
        File file = getConfigFile();
        if (!file.exists()) {
            INSTANCE = new ModConfig();
            save();
            return;
        }

        try (FileReader reader = new FileReader(file)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            if (loaded == null) {
                throw new IOException("config file is empty");
            }
            INSTANCE = loaded;
        } catch (Exception e) {
            backupBrokenFile(file);
            if (INSTANCE == null) {
                INSTANCE = new ModConfig();
            }
        }
    }

    private static void backupBrokenFile(File file) {
        File backup = new File(file.getParentFile(), file.getName() + ".broken-" + System.currentTimeMillis());
        try {
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            LoreLivekalopsia.LOGGER.error("lorelivekalopsia.json could not be read. A copy was saved to {}. Fix the original file and run /loreadmin reload.", backup.getName());
        } catch (IOException e) {
            LoreLivekalopsia.LOGGER.error("lorelivekalopsia.json could not be read, and the backup copy also failed.", e);
        }
    }

    public static boolean save() {
        if (INSTANCE == null) {
            INSTANCE = new ModConfig();
        }
        Path target = getConfigFile().toPath();
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.writeString(tmp, GSON.toJson(INSTANCE));
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            LoreLivekalopsia.LOGGER.error("Could not save lorelivekalopsia.json", e);
            return false;
        }
    }
}
