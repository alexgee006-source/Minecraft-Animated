package com.example.animatedskins.mixin;

import com.example.animatedskins.AnimatedSkinManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {

    /**
     * Swaps the skin texture for the local player only. Other players still see
     * their normal skins, because the server does not receive this change.
     */
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void animatedskins$animateLocalSkin(CallbackInfoReturnable<SkinTextures> cir) {
        if (MinecraftClient.getInstance().player != (Object) this) {
            return;
        }
        Identifier frame = AnimatedSkinManager.currentFrameId();
        if (frame == null) {
            return;
        }
        SkinTextures original = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(
                frame,
                original.textureUrl(),
                original.capeTexture(),
                original.elytraTexture(),
                original.model(),
                original.secure()
        ));
    }
}
