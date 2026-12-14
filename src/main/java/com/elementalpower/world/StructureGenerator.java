package com.elementalpower.world;

import com.elementalpower.data.ModAttachments;
import com.elementalpower.elements.Element;
import com.elementalpower.registry.ModBlocks;
import com.elementalpower.registry.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Pure-Java natural generation (no data packs). Freshly generated overworld chunks are queued and decorated on a
 * later tick. Every build stays inside its own chunk, so no neighbouring chunk is ever forced to load.
 */
public final class StructureGenerator {
    private record Pending(ServerLevel level, ChunkPos pos) {}

    private static final Deque<Pending> QUEUE = new ArrayDeque<>();
    private static final int SHRINE_RARITY = 180;
    private static final int DUNGEON_RARITY = 500;

    public static void init() {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            if (level.dimension() == Level.OVERWORLD && chunk.getInhabitedTime() == 0
                    && !chunk.hasAttached(ModAttachments.CHUNK_GENERATED)) {
                QUEUE.add(new Pending(level, chunk.getPos()));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (int i = 0; i < 4 && !QUEUE.isEmpty(); i++) {
                Pending next = QUEUE.poll();
                LevelChunk chunk = next.level.getChunkSource().getChunkNow(next.pos.x, next.pos.z);
                if (chunk == null || chunk.hasAttached(ModAttachments.CHUNK_GENERATED)) continue;
                chunk.setAttached(ModAttachments.CHUNK_GENERATED, true);
                decorate(next.level, next.pos);
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> QUEUE.clear());
    }

    private static void decorate(ServerLevel level, ChunkPos pos) {
        RandomSource random = RandomSource.create(level.getSeed() ^ (pos.x * 341873128712L + pos.z * 132897987541L));
        ores(level, pos, random);
        int roll = random.nextInt(DUNGEON_RARITY);
        Element element = Element.values()[random.nextInt(4)];
        int x = pos.getMinBlockX() + 8;
        int z = pos.getMinBlockZ() + 8;
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        if (y < level.getSeaLevel() - 1 || y > 200) return;
        BlockPos center = new BlockPos(x, y, z);
        if (roll == 0) dungeon(level, center, element, random);
        else if (random.nextInt(SHRINE_RARITY) == 0) shrine(level, center, element, random);
    }

    private static void ores(ServerLevel level, ChunkPos pos, RandomSource random) {
        for (int vein = 0; vein < 3; vein++) {
            Block ore = ModBlocks.ORES[random.nextInt(4)];
            BlockPos p = new BlockPos(pos.getMinBlockX() + 2 + random.nextInt(12), -40 + random.nextInt(80),
                    pos.getMinBlockZ() + 2 + random.nextInt(12));
            for (int i = 0; i < 6; i++) {
                BlockState there = level.getBlockState(p);
                if (there.is(Blocks.STONE) || there.is(Blocks.DEEPSLATE)) set(level, p, ore);
                p = p.relative(Direction.getRandom(random));
            }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        set(level, pos, block.defaultBlockState());
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static Block[] palette(Element e) {
        // floor, pillar, light
        return switch (e) {
            case FIRE -> new Block[]{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.SHROOMLIGHT};
            case ICE -> new Block[]{Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SEA_LANTERN};
            case LIGHTNING -> new Block[]{Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.OCHRE_FROGLIGHT};
            case NATURE -> new Block[]{Blocks.MOSSY_STONE_BRICKS, Blocks.OAK_LOG, Blocks.VERDANT_FROGLIGHT};
        };
    }

    private static void shrine(ServerLevel level, BlockPos c, Element element, RandomSource random) {
        Block[] p = palette(element);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                set(level, c.offset(dx, -1, dz), p[0]);
                set(level, c.offset(dx, -2, dz), p[0]);
                for (int dy = 0; dy <= 5; dy++) set(level, c.offset(dx, dy, dz), Blocks.AIR);
                if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                    for (int dy = 0; dy < 4; dy++) set(level, c.offset(dx, dy, dz), p[1]);
                    set(level, c.offset(dx, 4, dz), p[2]);
                }
            }
        }
        set(level, c, p[2]);
        set(level, c.above(), ModBlocks.ORES[element.ordinal()]);
        chest(level, c.offset(0, 0, -3), element, random, false);
    }

    private static void room(ServerLevel level, BlockPos floor, int half, int height, Block[] p) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                for (int dy = 0; dy <= height; dy++) {
                    boolean shell = dy == 0 || dy == height || Math.abs(dx) == half || Math.abs(dz) == half;
                    Block block = !shell ? Blocks.AIR : dy == 0 || dy == height ? p[0] : p[1];
                    if (dy == height && dx % 4 == 0 && dz % 4 == 0) block = p[2];
                    set(level, floor.offset(dx, dy, dz), block);
                }
            }
        }
    }

    private static void ladder(ServerLevel level, BlockPos bottom, int topY, Block wall) {
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = bottom.getY(); y <= topY; y++) {
            BlockPos p = new BlockPos(bottom.getX(), y, bottom.getZ());
            set(level, p.north(), wall);
            set(level, p, ladder);
        }
    }

    /** Surface marker -> ladder -> hall with loot -> hidden hatch under cracked bricks -> boss altar. */
    private static void dungeon(ServerLevel level, BlockPos surface, Element element, RandomSource random) {
        Block[] p = palette(element);
        int hallY = Math.max(level.getMinY() + 16, surface.getY() - 16);
        BlockPos hall = new BlockPos(surface.getX(), hallY, surface.getZ());
        BlockPos bossFloor = hall.below(9);
        room(level, bossFloor, 7, 8, p);
        room(level, hall, 6, 6, p);

        // entrance
        BlockPos shaft = hall.offset(4, 1, 4);
        ladder(level, shaft, surface.getY(), p[0]);
        for (int dx = 2; dx <= 6; dx += 4) {
            for (int dz = 2; dz <= 6; dz += 4) {
                for (int dy = 0; dy < 3; dy++) set(level, new BlockPos(hall.getX() + dx, surface.getY() + dy, hall.getZ() + dz), p[1]);
                set(level, new BlockPos(hall.getX() + dx, surface.getY() + 3, hall.getZ() + dz), p[2]);
            }
        }

        chest(level, hall.offset(-4, 1, -4), element, random, false);
        chest(level, hall.offset(4, 1, -4), element, random, false);

        // hidden route
        for (int dx = -5; dx <= -3; dx++) {
            for (int dz = 2; dz <= 4; dz++) set(level, hall.offset(dx, 0, dz), Blocks.CRACKED_STONE_BRICKS);
        }
        ladder(level, bossFloor.offset(-4, 1, 3), hallY - 1, p[0]);

        set(level, bossFloor.offset(0, 1, 0), ModBlocks.ALTARS[element.ordinal()]);
        chest(level, bossFloor.offset(0, 1, -5), element, random, true);
    }

    private static void chest(ServerLevel level, BlockPos pos, Element element, RandomSource random, boolean rare) {
        set(level, pos, Blocks.CHEST);
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        int e = element.ordinal();
        put(chest, random, ModItems.SHARDS[e], 6 + random.nextInt(8));
        put(chest, random, Items.IRON_INGOT, 2 + random.nextInt(6));
        put(chest, random, Items.GOLD_INGOT, 1 + random.nextInt(4));
        put(chest, random, Items.BREAD, 3 + random.nextInt(4));
        if (rare || random.nextInt(4) == 0) put(chest, random, ModItems.CORES[e], 1);
        if (rare) {
            put(chest, random, ModItems.ARMOR[e][random.nextInt(4)], 1);
            put(chest, random, Items.DIAMOND, 2 + random.nextInt(4));
            if (random.nextBoolean()) put(chest, random, ModItems.WEAPONS[e], 1);
        }
    }

    private static void put(ChestBlockEntity chest, RandomSource random, Item item, int count) {
        for (int tries = 0; tries < 20; tries++) {
            int slot = random.nextInt(chest.getContainerSize());
            if (chest.getItem(slot).isEmpty()) {
                chest.setItem(slot, new ItemStack(item, count));
                return;
            }
        }
    }
}
