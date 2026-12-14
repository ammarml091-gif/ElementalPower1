package com.elementalpower.mixin;

import com.elementalpower.client.ClientState;
import com.elementalpower.client.ElementalPowerClient;
import com.elementalpower.network.ActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While in combat stance, left click drives the mod's combat system instead of vanilla attack/mining. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void elementalpower$attack(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && ClientState.data.stance && !player.isSpectator()) {
            ElementalPowerClient.send(ActionPayload.LIGHT, 0);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void elementalpower$noMining(boolean leftClick, CallbackInfo ci) {
        if (player != null && ClientState.data.stance && !player.isSpectator()) ci.cancel();
    }
}
