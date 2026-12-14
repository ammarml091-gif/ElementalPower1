package com.elementalpower.registry;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.bosses.ElementalBoss;
import com.elementalpower.bosses.FrostQueen;
import com.elementalpower.bosses.InfernalKing;
import com.elementalpower.bosses.NatureGuardian;
import com.elementalpower.bosses.ThunderDragon;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.entities.SpellProjectile;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;


public final class ModEntities {
    public static final EntityType<SpellProjectile> FIRE_ORB = effect("fire_orb", SpellProjectile::new, 0.6f, 0.6f);
    public static final EntityType<SpellProjectile> ICE_SHARD = effect("ice_shard", SpellProjectile::new, 0.4f, 0.4f);
    public static final EntityType<EffectEntity> ICE_SPIKE = effect("ice_spike", EffectEntity::new, 1f, 2.5f);
    public static final EntityType<EffectEntity> THUNDER_PILLAR = effect("thunder_pillar", EffectEntity::new, 1f, 6f);
    public static final EntityType<EffectEntity> VINE = effect("vine", EffectEntity::new, 0.8f, 2f);
    @SuppressWarnings("unchecked")
    public static final EntityType<EffectEntity>[] CIRCLES = new EntityType[4];
    @SuppressWarnings("unchecked")
    public static final EntityType<EffectEntity>[] GRAND_CIRCLES = new EntityType[4];

    static {
        for (Element e : Element.values()) {
            CIRCLES[e.ordinal()] = effect("circle_" + e.id, EffectEntity::new, 6f, 0.2f);
            GRAND_CIRCLES[e.ordinal()] = effect("grand_circle_" + e.id, EffectEntity::new, 16f, 0.2f);
        }
    }

    public static final EntityType<InfernalKing> INFERNAL_KING = boss("infernal_king", InfernalKing::new, 1.4f, 3.4f);
    public static final EntityType<FrostQueen> FROST_QUEEN = boss("frost_queen", FrostQueen::new, 1.0f, 3.0f);
    public static final EntityType<ThunderDragon> THUNDER_DRAGON = boss("thunder_dragon", ThunderDragon::new, 2.6f, 2.4f);
    public static final EntityType<NatureGuardian> NATURE_GUARDIAN = boss("nature_guardian", NatureGuardian::new, 1.8f, 3.6f);

    public static EntityType<? extends ElementalBoss> bossFor(Element element) {
        return switch (element) {
            case FIRE -> INFERNAL_KING;
            case ICE -> FROST_QUEEN;
            case LIGHTNING -> THUNDER_DRAGON;
            case NATURE -> NATURE_GUARDIAN;
        };
    }

    private static <T extends Entity> EntityType<T> effect(String name, EntityType.EntityFactory<T> factory, float w, float h) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ElementalPowerMod.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(w, h).noSave().fireImmune().clientTrackingRange(8).updateInterval(1).build(key));
    }

    private static <T extends Entity> EntityType<T> boss(String name, EntityType.EntityFactory<T> factory, float w, float h) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ElementalPowerMod.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MONSTER)
                .sized(w, h).fireImmune().clientTrackingRange(10).build(key));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(INFERNAL_KING, ElementalBoss.attributes(400, 12, 0.28));
        FabricDefaultAttributeRegistry.register(FROST_QUEEN, ElementalBoss.attributes(350, 9, 0.30));
        FabricDefaultAttributeRegistry.register(THUNDER_DRAGON, ElementalBoss.attributes(450, 12, 0.32));
        FabricDefaultAttributeRegistry.register(NATURE_GUARDIAN, ElementalBoss.attributes(500, 14, 0.24));
    }
}
