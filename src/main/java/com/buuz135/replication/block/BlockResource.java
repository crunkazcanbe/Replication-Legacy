package com.buuz135.replication.block;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/** replica_block, raw_replica_block and deepslate_replica_ore. */
public class BlockResource extends Block {

    private final boolean ore;

    public BlockResource(String name, float hardness, float resistance, boolean ore) {
        super(Material.ROCK, MapColor.BLACK);
        this.ore = ore;
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(ore ? SoundType.STONE : SoundType.METAL);
        setHarvestLevel("pickaxe", ore ? 2 : 1);
        setRegistryName(Replication.MOD_ID, name);
        setTranslationKey(Replication.MOD_ID + "." + name);
        setCreativeTab(Replication.TAB);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return ore ? ReplicationRegistry.RAW_REPLICA : super.getItemDropped(state, rand, fortune);
    }

    @Override
    public int quantityDropped(Random random) {
        return ore ? 2 + random.nextInt(4) : 1; // upstream loot: uniform 2..5
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        if (!ore || fortune <= 0) return quantityDropped(random);
        int bonus = Math.max(0, random.nextInt(fortune + 2) - 1); // vanilla ore bonus formula
        return quantityDropped(random) * (bonus + 1);
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return ore ? MathHelper.getInt(RANDOM, 3, 7) : 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return ore ? BlockRenderLayer.CUTOUT : BlockRenderLayer.SOLID;
    }
}
