package com.elementalpower.world;

import com.elementalpower.bosses.ElementalBoss;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.items.Forge;
import com.elementalpower.registry.ModEntities;
import com.elementalpower.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Right click with 4 matching shards in the inventory to summon that element's boss. */
public class BossAltarBlock extends Block {
    private final Element element;

    public BossAltarBlock(Element element, Properties properties) {
        super(properties);
        this.element = element;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player user, BlockHitResult hit) {
        if (!(world instanceof ServerLevel level) || !(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!level.getEntitiesOfClass(ElementalBoss.class, new AABB(pos).inflate(48), b -> b.element() == element).isEmpty()) {
            player.displayClientMessage(Component.literal("The guardian is already here."), true);
            return InteractionResult.SUCCESS;
        }
        if (!Forge.pay(player, List.of(new Forge.Cost(ModItems.SHARDS[element.ordinal()], 4)))) return InteractionResult.SUCCESS;
        ElementalBoss boss = ModEntities.bossFor(element).create(level, EntitySpawnReason.TRIGGERED);
        if (boss == null) return InteractionResult.FAIL;
        boss.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0);
        // tougher for groups
        long party = level.players().stream().filter(p -> p.blockPosition().closerThan(pos, 32)).count();
        AttributeInstance health = boss.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(health.getBaseValue() * (1 + 0.5 * Math.max(0, party - 1)));
            boss.setHealth(boss.getMaxHealth());
        }
        level.addFreshEntity(boss);
        EffectEntity.spawn(level, ModEntities.GRAND_CIRCLES[element.ordinal()], Vec3.atBottomCenterOf(pos.above()), 60);
        element.burst(level, Vec3.atCenterOf(pos.above()), 120, 1.5);
        return InteractionResult.SUCCESS;
    }
}
