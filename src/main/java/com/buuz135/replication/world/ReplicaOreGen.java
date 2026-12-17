package com.buuz135.replication.world;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.ReplicationRegistry;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/** Upstream: 5 veins of 10 per chunk in the deepslate layer of the overworld. 1.12 has no deepslate, so the deep stone layer. */
public class ReplicaOreGen implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        ReplicationConfig.Worldgen cfg = ReplicationConfig.worldgen;
        if (!cfg.GENERATE_ORE) return;
        boolean allowed = false;
        for (int dim : cfg.DIMENSION_WHITELIST) if (dim == world.provider.getDimension()) allowed = true;
        if (!allowed) return;
        WorldGenMinable gen = new WorldGenMinable(ReplicationRegistry.DEEPSLATE_REPLICA_ORE.getDefaultState(), cfg.VEIN_SIZE, BlockMatcher.forBlock(Blocks.STONE));
        int min = Math.min(cfg.MIN_Y, cfg.MAX_Y), max = Math.max(cfg.MIN_Y, cfg.MAX_Y);
        for (int i = 0; i < cfg.VEINS_PER_CHUNK; i++) {
            // trapezoid like upstream: sum of two uniform rolls favours the middle of the range
            int y = min + (random.nextInt(max - min + 1) + random.nextInt(max - min + 1)) / 2;
            gen.generate(world, random, new BlockPos(chunkX * 16 + 8 + random.nextInt(16), y, chunkZ * 16 + 8 + random.nextInt(16)));
        }
    }
}
