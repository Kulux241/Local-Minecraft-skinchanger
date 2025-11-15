package com.localskinchanger;

import com.localskinchanger.gui.SkinSelectorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.File;

public class SkinChangerClient implements ClientModInitializer {

    public static Identifier customSkinIdentifier = null;
    public static String currentSkinName = null;
    public static PlayerSkinType customSkinModel = PlayerSkinType.WIDE;
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        System.out.println("Skin Changer Mod Loaded!");

        File skinsFolder = new File(MinecraftClient.getInstance().runDirectory, "skins");
        if (!skinsFolder.exists()) {
            skinsFolder.mkdirs();
        }

        openMenuKey = new KeyBinding(
                "key.skinchanger.openmenu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                KeyBinding.Category.MISC
        );
        KeyBindingHelper.registerKeyBinding(openMenuKey);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenuKey.wasPressed()) {
                client.setScreen(new SkinSelectorScreen());
            }
        });
    }

    public static void resetSkin() {
        customSkinIdentifier = null;
        currentSkinName = null;
        customSkinModel = PlayerSkinType.WIDE;
    }
}