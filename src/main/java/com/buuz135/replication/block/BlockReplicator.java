package com.buuz135.replication.block;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.tile.TileReplicator;
import com.buuz135.replication.util.Sideness;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class BlockReplicator extends BlockMachine {

    public static final PropertyBool HAS_ENCLOSURE = PropertyBool.create("has_enclosure");
    public static final PropertyBool HAS_MOTOR = PropertyBool.create("has_motor");

    public BlockReplicator() {
        super("replicator", TileReplicator::new, 0, (dir, side) -> dir != EnumFacing.UP && (side == Sideness.BOTTOM || side == Sideness.BACK));
        setDefaultState(getDefaultState().withProperty(HAS_ENCLOSURE, false).withProperty(HAS_MOTOR, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, HAS_ENCLOSURE, HAS_MOTOR);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return super.getStateFromMeta(meta).withProperty(HAS_ENCLOSURE, (meta & 4) != 0).withProperty(HAS_MOTOR, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return super.getMetaFromState(state) | (state.getValue(HAS_ENCLOSURE) ? 4 : 0) | (state.getValue(HAS_MOTOR) ? 8 : 0);
    }

    @Override
    protected void onBroken(World world, BlockPos pos, IBlockState state, @Nullable TileEntity te) {
        if (te instanceof TileReplicator) ((TileReplicator) te).onBroken();
        if (state.getValue(HAS_MOTOR)) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(ReplicationRegistry.REPLICATOR_MOTOR));
        if (state.getValue(HAS_ENCLOSURE)) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(ReplicationRegistry.REPLICATOR_ENCLOSURE));
    }
}
