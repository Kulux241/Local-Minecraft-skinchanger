package com.localskinchanger.mixin;

import com.localskinchanger.SkinChangerClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class PlayerSkinMixin {

    @Inject(method = "getSkinTexture", at = @At("RETURN"), cancellable = true)
    private void changeLocalSkin(CallbackInfoReturnable<Identifier> cir) {
        AbstractClientPlayerEntity player = (AbstractClientPlayerEntity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && player.getUuid().equals(client.player.getUuid())) {
            if (SkinChangerClient.customSkinIdentifier != null) {
                cir.setReturnValue(SkinChangerClient.customSkinIdentifier);
            }
        }
    }

    @Inject(method = "getModel", at = @At("RETURN"), cancellable = true)
    private void changeLocalModel(CallbackInfoReturnable<String> cir) {
        AbstractClientPlayerEntity player = (AbstractClientPlayerEntity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && player.getUuid().equals(client.player.getUuid())) {
            if (SkinChangerClient.customSkinIdentifier != null) {
                cir.setReturnValue(SkinChangerClient.customSkinModel);
            }
        }
    }
}