package com.localskinchanger.mixin;

import com.localskinchanger.SkinChangerClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class PlayerSkinMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void changeLocalSkin(CallbackInfoReturnable<SkinTextures> cir) {
        AbstractClientPlayerEntity player = (AbstractClientPlayerEntity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        // Only change skin for the local player
        if (client.player != null && player.getUuid().equals(client.player.getUuid())) {
            if (SkinChangerClient.customSkinIdentifier != null) {
                // Get the original skin textures
                SkinTextures original = cir.getReturnValue();

                // Create a TextureAsset implementation
                AssetInfo.TextureAsset customTexture = new AssetInfo.TextureAsset() {
                    @Override
                    public net.minecraft.util.Identifier id() {
                        return SkinChangerClient.customSkinIdentifier;
                    }

                    @Override
                    public net.minecraft.util.Identifier texturePath() {
                        return SkinChangerClient.customSkinIdentifier;
                    }
                };

                // Create new SkinTextures with custom texture AND custom model type
                SkinTextures modified = new SkinTextures(
                        customTexture,                      // Custom skin texture
                        original.cape(),                    // Keep original cape
                        original.elytra(),                  // Keep original elytra
                        SkinChangerClient.customSkinModel,  // Use detected model type!
                        original.secure()                   // Keep security flag
                );

                cir.setReturnValue(modified);
            }
        }
    }
}