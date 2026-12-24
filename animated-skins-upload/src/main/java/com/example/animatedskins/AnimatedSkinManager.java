package com.example.animatedskins;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Loads a folder of PNG frames (config/animated-skins/&lt;name&gt;/) and reports which
 * frame should be shown as the local player's skin right now.
 *
 * Layout:
 *   config/animated-skins/config.json        {"enabled": true, "active": "example"}
 *   config/animated-skins/example/frame_01.png, frame_02.png, ...   (64x64 or 64x32)
 *   config/animated-skins/example/skin.json  {"frameMs": 100}        (optional)
 */
public final class AnimatedSkinManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("animatedskins");
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("animated-skins");
    private static final long DEFAULT_FRAME_MS = 100L;

    private static final List<Identifier> frames = new ArrayList<>();
    private static long frameMs = DEFAULT_FRAME_MS;
    private static boolean enabled = false;

    private AnimatedSkinManager() {
    }

    /** Called once when the client has started. */
    public static void load() {
        try {
            Files.createDirectories(ROOT);
            JsonObject config = readOrCreateConfig();
            enabled = config.has("enabled") && config.get("enabled").getAsBoolean();
            if (!enabled) {
                LOGGER.info("Animated skins disabled in config.");
                return;
            }

            String name = config.has("active") ? config.get("active").getAsString() : "example";
            Path dir = ROOT.resolve(name);
            if (!Files.isDirectory(dir)) {
                LOGGER.warn("Animated skin folder not found: {}", dir);
                return;
            }

            frameMs = readFrameMs(dir.resolve("skin.json"));
            List<Path> files;
            try (Stream<Path> stream = Files.list(dir)) {
                files = stream
                        .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                        .sorted(Comparator.comparingLong(AnimatedSkinManager::frameNumber)
                                .thenComparing(p -> p.getFileName().toString()))
                        .toList();
            }
            if (files.isEmpty()) {
                LOGGER.warn("No PNG frames found in {}", dir);
                return;
            }

            // Sanitize the name for use in an Identifier path (lowercase a-z, 0-9, / . _ -).
            String safeName = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
            var textureManager = MinecraftClient.getInstance().getTextureManager();

            int index = 0;
            for (Path file : files) {
                try (InputStream in = Files.newInputStream(file)) {
                    NativeImage image = NativeImage.read(in);
                    boolean validSize = image.getWidth() == 64
                            && (image.getHeight() == 64 || image.getHeight() == 32);
                    if (!validSize) {
                        LOGGER.warn("Skipping {}: skins must be 64x64 or 64x32, got {}x{}",
                                file.getFileName(), image.getWidth(), image.getHeight());
                        image.close();
                        continue;
                    }

                    Identifier id = Identifier.of("animatedskins", safeName + "/" + index);
                    NativeImageBackedTexture texture = new NativeImageBackedTexture(id::toString, image);
                    textureManager.registerTexture(id, texture);
                    texture.upload();
                    frames.add(id);
                    index++;
                }
            }

            LOGGER.info("Loaded {} animated skin frame(s) from '{}' at {} ms per frame.",
                    frames.size(), name, frameMs);
        } catch (IOException e) {
            LOGGER.error("Failed to load animated skins", e);
            frames.clear();
        }
    }

    /**
     * Returns the texture to show for the local player right now, or null when
     * animation is disabled or no frames are loaded. Frame selection uses the
     * wall clock, so the animation keeps running even if the frame rate drops.
     */
    public static Identifier currentFrameId() {
        if (!enabled || frames.isEmpty()) {
            return null;
        }
        long slot = System.currentTimeMillis() / frameMs;
        return frames.get((int) (slot % frames.size()));
    }

    private static JsonObject readOrCreateConfig() throws IOException {
        Path configFile = ROOT.resolve("config.json");
        if (!Files.exists(configFile)) {
            Files.writeString(configFile, "{\n  \"enabled\": true,\n  \"active\": \"example\"\n}\n");
        }
        return JsonParser.parseString(Files.readString(configFile)).getAsJsonObject();
    }

    private static long readFrameMs(Path skinJson) {
        if (!Files.exists(skinJson)) {
            return DEFAULT_FRAME_MS;
        }
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(skinJson)).getAsJsonObject();
            long ms = obj.has("frameMs") ? obj.get("frameMs").getAsLong() : DEFAULT_FRAME_MS;
            return Math.max(10L, ms);
        } catch (Exception e) {
            LOGGER.warn("Could not read {}, using default frame time", skinJson, e);
            return DEFAULT_FRAME_MS;
        }
    }

    /** Sort key so frame_2.png comes before frame_10.png. */
    private static long frameNumber(Path p) {
        String digits = p.getFileName().toString().replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(digits.length() > 18 ? digits.substring(0, 18) : digits);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
