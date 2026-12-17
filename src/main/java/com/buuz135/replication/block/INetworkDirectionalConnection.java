package com.buuz135.replication.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public interface INetworkDirectionalConnection {
    boolean canConnect(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing direction);
}
