package com.elementalpower.animations;

import com.elementalpower.client.ClientState;
import com.elementalpower.network.AuraPayload;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Small keyframe animation system for the player model. Keyframes live in
 * assets/elementalpower/animations/player/*.json (rotations in degrees, times in ticks).
 */
public final class PlayerAnimator {
    public static final class Clip {
        public float length = 10;
        public boolean loop;
        final Map<String, TreeMap<Float, float[]>> bones = new HashMap<>();

        public float[] sample(String bone, float time) {
            TreeMap<Float, float[]> keys = bones.get(bone);
            if (keys == null) return null;
            Map.Entry<Float, float[]> a = keys.floorEntry(time);
            Map.Entry<Float, float[]> b = keys.higherEntry(time);
            if (a == null) return keys.firstEntry().getValue();
            if (b == null) return a.getValue();
            float t = (time - a.getKey()) / (b.getKey() - a.getKey());
            t = t * t * (3 - 2 * t); // smoothstep
            float[] out = new float[3];
            for (int i = 0; i < 3; i++) out[i] = a.getValue()[i] + (b.getValue()[i] - a.getValue()[i]) * t;
            return out;
        }
    }

    private record Playing(String name, int startTick) {}

    private static final Map<String, Clip> CLIPS = new HashMap<>();
    private static final Map<Integer, Playing> ACTIVE = new HashMap<>();
    private static final Map<Integer, Boolean> GROUNDED = new HashMap<>();

    public static Clip clip(String name) {
        return CLIPS.computeIfAbsent(name, PlayerAnimator::load);
    }

    private static Clip load(String name) {
        Clip clip = new Clip();
        String path = "/assets/elementalpower/animations/player/" + name + ".json";
        try (Reader reader = new InputStreamReader(PlayerAnimator.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            clip.length = json.get("length").getAsFloat();
            clip.loop = json.get("loop").getAsBoolean();
            for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
                TreeMap<Float, float[]> keys = new TreeMap<>();
                for (Map.Entry<String, JsonElement> key : bone.getValue().getAsJsonObject().entrySet()) {
                    JsonArray v = key.getValue().getAsJsonArray();
                    keys.put(Float.parseFloat(key.getKey()), new float[]{v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat()});
                }
                clip.bones.put(bone.getKey(), keys);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load animation " + path, e);
        }
        return clip;
    }

    public static void play(Entity entity, String name) {
        ACTIVE.put(entity.getId(), new Playing(name, entity.tickCount));
    }

    /** Name of the one-shot animation this entity is playing, or null. */
    public static String current(Entity entity) {
        Playing p = ACTIVE.get(entity.getId());
        return p != null && entity.tickCount - p.startTick < clip(p.name).length ? p.name : null;
    }

    public static float elapsed(Entity entity, float partialTick) {
        Playing p = ACTIVE.get(entity.getId());
        return p == null ? 0 : entity.tickCount - p.startTick + partialTick;
    }

    public static void tick(Minecraft mc) {
        for (Player player : mc.level.players()) {
            boolean grounded = player.onGround();
            Boolean before = GROUNDED.put(player.getId(), grounded);
            if (before != null && !before && grounded && current(player) == null && !player.isInWater()) play(player, "land");
        }
    }

    public static void apply(HumanoidModel<?> model, int entityId, float age) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(entityId) instanceof Player player)) return;
        if (player.isPassenger() || player.isSleeping() || player.isFallFlying() || player.isSwimming()) return;

        AuraPayload aura = ClientState.AURAS.get(entityId);
        boolean stance = aura != null && aura.stance();
        double speed = player.getDeltaMovement().horizontalDistanceSqr();

        // locomotion layer: additive on top of the vanilla walk cycle
        String base = !player.onGround() ? "jump" : player.isSprinting() ? "run" : speed > 0.002 ? "walk" : "idle";
        Clip loop = clip(base);
        layer(model, loop, age % loop.length, 1f, true);
        if (stance) layer(model, clip("stance"), age % clip("stance").length, 1f, true);

        Playing playing = ACTIVE.get(entityId);
        if (playing != null) {
            Clip clip = clip(playing.name);
            float time = age - playing.startTick;
            if (time >= 0 && time <= clip.length) {
                float weight = Math.min(1f, Math.min((time + 1) / 2f, (clip.length - time) / 3f));
                layer(model, clip, time, weight, false);
            }
        }
    }

    private static void layer(HumanoidModel<?> m, Clip clip, float time, float weight, boolean additive) {
        rotate(m.head, clip.sample("head", time), weight, true);
        rotate(m.body, clip.sample("body", time), weight, additive);
        rotate(m.rightArm, clip.sample("right_arm", time), weight, additive);
        rotate(m.leftArm, clip.sample("left_arm", time), weight, additive);
        rotate(m.rightLeg, clip.sample("right_leg", time), weight, additive);
        rotate(m.leftLeg, clip.sample("left_leg", time), weight, additive);
        float[] offset = clip.sample("root", time);
        if (offset != null) {
            m.root().y -= offset[1] * weight;
            m.root().z += offset[2] * weight;
        }
    }

    private static void rotate(ModelPart part, float[] deg, float weight, boolean additive) {
        if (deg == null) return;
        float rad = (float) (Math.PI / 180);
        if (additive) {
            part.xRot += deg[0] * rad * weight;
            part.yRot += deg[1] * rad * weight;
            part.zRot += deg[2] * rad * weight;
        } else {
            part.xRot += (deg[0] * rad - part.xRot) * weight;
            part.yRot += (deg[1] * rad - part.yRot) * weight;
            part.zRot += (deg[2] * rad - part.zRot) * weight;
        }
    }
}
