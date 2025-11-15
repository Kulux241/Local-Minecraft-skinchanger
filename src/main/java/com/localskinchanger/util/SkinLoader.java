package com.localskinchanger.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class SkinLoader {

    private static final Map<String, Identifier> loadedSkins = new HashMap<>();
    private static final Map<String, PlayerSkinType> skinModels = new HashMap<>();

    public static Identifier loadSkinTexture(String fileName, String suffix) {
        String cacheKey = fileName + "_" + suffix;

        if (loadedSkins.containsKey(cacheKey)) {
            return loadedSkins.get(cacheKey);
        }

        try {
            File skinsFolder = new File(MinecraftClient.getInstance().runDirectory, "skins");
            File skinFile = new File(skinsFolder, fileName);

            if (!skinFile.exists()) {
                System.out.println("[Skin Changer] Skin file not found: " + skinFile.getAbsolutePath());
                return null;
            }

            InputStream stream = new FileInputStream(skinFile);
            NativeImage image = NativeImage.read(stream);

            // Detect model type from filename
            PlayerSkinType modelType = detectModelType(fileName);
            skinModels.put(fileName, modelType);

            NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> fileName, image);

            Identifier id = Identifier.of("skinchanger", fileName.replace(".png", "") + "_" + suffix);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);

            loadedSkins.put(cacheKey, id);
            System.out.println("[Skin Changer] Successfully loaded skin: " + fileName + " (Model: " + modelType + ")");
            return id;

        } catch (Exception e) {
            System.out.println("[Skin Changer] Error loading skin: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private static PlayerSkinType detectModelType(String fileName) {
        // Check filename for hints
        String lowerName = fileName.toLowerCase();
        if (lowerName.contains("slim") || lowerName.contains("alex")) {
            System.out.println("[Skin Changer] Detected SLIM model from filename: " + fileName);
            return PlayerSkinType.SLIM;
        }

        System.out.println("[Skin Changer] Detected WIDE model for: " + fileName);
        return PlayerSkinType.WIDE;
    }

    public static PlayerSkinType getSkinModel(String fileName) {
        return skinModels.getOrDefault(fileName, PlayerSkinType.WIDE);
    }

    public static void clearCache() {
        loadedSkins.clear();
        skinModels.clear();
    }
}