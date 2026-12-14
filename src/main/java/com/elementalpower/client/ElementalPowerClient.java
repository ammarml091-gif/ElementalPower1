package com.elementalpower.client;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.animations.PlayerAnimator;
import com.elementalpower.elements.Element;
import com.elementalpower.gui.ElementScreen;
import com.elementalpower.gui.ForgeScreen;
import com.elementalpower.gui.SkillScreen;
import com.elementalpower.hud.ElementHud;
import com.elementalpower.network.ActionPayload;
import com.elementalpower.network.AnimPayload;
import com.elementalpower.network.AuraPayload;
import com.elementalpower.network.FxPayload;
import com.elementalpower.network.SyncPayload;
import com.elementalpower.registry.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ElementalPowerClient implements ClientModInitializer {
    private static final KeyMapping[] SKILLS = new KeyMapping[4];
    private static KeyMapping heavy, dash, stance, target, skillMenu, elementMenu, forgeMenu;

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.elementalpower." + name,
                InputConstants.Type.KEYSYM, code, "category.elementalpower"));
    }

    public static void send(int action, int arg) {
        ClientPlayNetworking.send(new ActionPayload(action, arg));
    }

    @Override
    public void onInitializeClient() {
        int[] codes = {GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V};
        for (int i = 0; i < 4; i++) SKILLS[i] = key("skill" + (i + 1), codes[i]);
        heavy = key("heavy", GLFW.GLFW_KEY_X);
        dash = key("dash", GLFW.GLFW_KEY_LEFT_ALT);
        stance = key("stance", GLFW.GLFW_KEY_Z);
        target = key("target", GLFW.GLFW_KEY_B);
        skillMenu = key("skills", GLFW.GLFW_KEY_H);
        elementMenu = key("elements", GLFW.GLFW_KEY_J);
        forgeMenu = key("forge", GLFW.GLFW_KEY_K);

        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE,
                (p, context) -> ClientState.sync(p.data(), p.serverTime(), p.targetId()));
        ClientPlayNetworking.registerGlobalReceiver(AnimPayload.TYPE, (p, context) -> {
            if (context.client().level == null) return;
            Entity entity = context.client().level.getEntity(p.entityId());
            if (entity != null) PlayerAnimator.play(entity, p.animation());
        });
        ClientPlayNetworking.registerGlobalReceiver(AuraPayload.TYPE,
                (p, context) -> ClientState.AURAS.put(p.entityId(), p));
        ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE, (p, context) -> {
            if (p.kind() == FxPayload.ELEMENT_MENU) ClientState.openElementMenu = true;
            else ClientState.fx(p);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register(ElementHud::render);
        renderers();
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        ClientState.tick();
        PlayerAnimator.tick(mc);
        Effects.tick(mc);
        if (ClientState.openElementMenu && mc.screen == null) {
            ClientState.openElementMenu = false;
            mc.setScreen(new ElementScreen());
        }
        for (int i = 0; i < 4; i++) while (SKILLS[i].consumeClick()) send(ActionPayload.SKILL, i);
        while (heavy.consumeClick()) send(ActionPayload.HEAVY, 0);
        while (dash.consumeClick()) send(ActionPayload.DASH, 0);
        while (stance.consumeClick()) send(ActionPayload.STANCE, 0);
        while (target.consumeClick()) send(ActionPayload.TARGET, 0);
        while (skillMenu.consumeClick()) mc.setScreen(new SkillScreen());
        while (elementMenu.consumeClick()) mc.setScreen(new ElementScreen());
        while (forgeMenu.consumeClick()) mc.setScreen(new ForgeScreen());
    }

    private static void renderers() {
        geo(ModEntities.FIRE_ORB, "fire_orb", 1f, false);
        geo(ModEntities.ICE_SHARD, "ice_shard", 1f, false);
        geo(ModEntities.ICE_SPIKE, "ice_spike", 1f, false);
        geo(ModEntities.THUNDER_PILLAR, "thunder_pillar", 1f, false);
        geo(ModEntities.VINE, "vine", 1f, false);
        for (Element e : Element.values()) {
            geo(ModEntities.CIRCLES[e.ordinal()], "circle_" + e.id, 1f, false);
            geo(ModEntities.GRAND_CIRCLES[e.ordinal()], "circle_" + e.id, 3f, false);
        }
        geo(ModEntities.INFERNAL_KING, "infernal_king", 1.3f, true);
        geo(ModEntities.FROST_QUEEN, "frost_queen", 1.2f, true);
        geo(ModEntities.THUNDER_DRAGON, "thunder_dragon", 1.4f, true);
        geo(ModEntities.NATURE_GUARDIAN, "nature_guardian", 1.4f, true);
    }

    private static <T extends Entity & GeoEntity> void geo(EntityType<T> type, String name, float scale, boolean turnsHead) {
        boolean glows = !(name.equals("infernal_king") || name.equals("nature_guardian"));
        EntityRendererProvider<T> provider = context -> {
            GeoEntityRenderer<T> renderer = new GeoEntityRenderer<T>(context,
                    new DefaultedEntityGeoModel<T>(ElementalPowerMod.id(name), turnsHead)) {
                @Override
                protected int getBlockLightLevel(T entity, BlockPos pos) {
                    return glows ? 15 : super.getBlockLightLevel(entity, pos);
                }
            };
            return renderer.withScale(scale);
        };
        EntityRendererRegistry.register(type, provider);
    }
}
