package com.elementalpower.mixin;

import com.elementalpower.animations.PlayerAnimator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person swing, thrust, casting and equip motion. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void elementalpower$push(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                     float swing, ItemStack stack, float equip, PoseStack pose,
                                     MultiBufferSource buffers, int light, CallbackInfo ci) {
        pose.pushPose();
        String anim = PlayerAnimator.current(player);
        if (hand != InteractionHand.MAIN_HAND || anim == null) return;
        float t = PlayerAnimator.elapsed(player, partialTick) / PlayerAnimator.clip(anim).length;
        float wave = (float) Math.sin(Math.min(1f, t) * Math.PI);
        switch (anim) {
            case "light_1" -> {
                pose.translate(-0.5f * wave, 0.05f * wave, -0.2f * wave);
                pose.mulPose(Axis.ZP.rotationDegrees(65 * wave));
            }
            case "light_2" -> {
                pose.translate(0.25f * wave, 0.1f * wave, -0.3f * wave);
                pose.mulPose(Axis.ZP.rotationDegrees(-55 * wave));
            }
            case "light_3", "heavy" -> {
                pose.translate(-0.2f * wave, 0.35f * wave, -0.3f * wave);
                pose.mulPose(Axis.XP.rotationDegrees(t < 0.4f ? 50 * wave : -75 * wave));
            }
            case "spear_thrust" -> {
                pose.translate(-0.2f * wave, 0.1f * wave, -0.8f * wave);
                pose.mulPose(Axis.XP.rotationDegrees(-60 * wave));
            }
            case "equip" -> pose.mulPose(Axis.YP.rotationDegrees(360 * Math.min(1f, t)));
            case "land", "dash" -> pose.translate(0, -0.12f * wave, 0);
            default -> {
                pose.translate(-0.15f * wave, 0.2f * wave, -0.1f * wave);
                pose.mulPose(Axis.XP.rotationDegrees(30 * wave));
            }
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void elementalpower$pop(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                    float swing, ItemStack stack, float equip, PoseStack pose,
                                    MultiBufferSource buffers, int light, CallbackInfo ci) {
        pose.popPose();
    }
}
