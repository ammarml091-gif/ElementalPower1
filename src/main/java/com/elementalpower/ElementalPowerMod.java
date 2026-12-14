package com.elementalpower;

import com.elementalpower.combat.CombatManager;
import com.elementalpower.combat.Scheduler;
import com.elementalpower.data.ModAttachments;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.registry.ModBlocks;
import com.elementalpower.registry.ModEntities;
import com.elementalpower.registry.ModItems;
import com.elementalpower.registry.ModSounds;
import com.elementalpower.world.StructureGenerator;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

public class ElementalPowerMod implements ModInitializer {
    public static final String MOD_ID = "elementalpower";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();
        ModAttachments.init();
        Scheduler.init();
        ServerNetworking.init();
        CombatManager.init();
        com.elementalpower.items.Forge.init();
        StructureGenerator.init();
    }
}
