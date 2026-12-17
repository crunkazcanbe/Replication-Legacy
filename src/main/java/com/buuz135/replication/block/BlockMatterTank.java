package com.buuz135.replication.block;

import com.buuz135.replication.tile.TileMatterTank;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Matter tank / creative matter tank: keeps its matter when broken (item tag BlockEntityTag, placed back by vanilla). */
public class BlockMatterTank extends BlockMachine {

    private final boolean creative;

    public BlockMatterTank(String name, boolean creative) {
        super(name, () -> new TileMatterTank(creative), 0, (dir, side) -> dir == EnumFacing.UP || dir == EnumFacing.DOWN);
        this.creative = creative;
        setBox(3, 0, 3, 13, 16, 13);
    }

    public ItemStack stackWithContents(@Nullable TileEntity te) {
        ItemStack stack = new ItemStack(this);
        if (te instanceof TileMatterTank && !((TileMatterTank) te).tank.getMatter().isEmpty()) {
            NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
            tag.removeTag("x");
            tag.removeTag("y");
            tag.removeTag("z");
            tag.removeTag("id");
            NBTTagCompound root = new NBTTagCompound();
            root.setTag("BlockEntityTag", tag);
            stack.setTagCompound(root);
        }
        return stack;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        // dropped in harvestBlock / removedByPlayer with the tile contents
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (willHarvest) return true; // keep the tile until harvestBlock ran
        return super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable TileEntity te, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, te, tool);
        spawnAsEntity(world, pos, stackWithContents(te));
        world.setBlockToAir(pos);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }

    public boolean isCreative() {
        return creative;
    }
}
