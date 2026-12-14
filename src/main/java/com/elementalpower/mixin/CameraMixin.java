package com.elementalpower.mixin;

import com.elementalpower.client.ClientState;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Screen shake. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Shadow public abstract float getXRot();

    @Shadow public abstract float getYRot();

    @Inject(method = "setup", at = @At("TAIL"))
    private void elementalpower$shake(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                      float partialTick, CallbackInfo ci) {
        if (ClientState.shakeTicks <= 0) return;
        float amount = ClientState.shakeStrength * Math.min(1f, ClientState.shakeTicks / 10f);
        float time = (entity.tickCount + partialTick) * 2.3f;
        setRotation(getYRot() + (float) Math.sin(time * 1.7f) * amount, getXRot() + (float) Math.cos(time * 2.1f) * amount);
    }
}
