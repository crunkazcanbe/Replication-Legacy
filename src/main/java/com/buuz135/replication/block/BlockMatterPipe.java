package com.buuz135.replication.block;

import com.buuz135.replication.Replication;
import com.buuz135.replication.network.NetworkManager;
import com.buuz135.replication.tile.TileMatterPipe;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Matter network pipe: connections come from the neighbours (actual state), same rules as upstream getConnectionType. */
public class BlockMatterPipe extends Block implements INetworkDirectionalConnection, ITileEntityProvider {

    public static final PropertyBool[] DIRECTIONS = new PropertyBool[6];
    private static final AxisAlignedBB CENTER = new AxisAlignedBB(5 / 16D, 5 / 16D, 5 / 16D, 11 / 16D, 11 / 16D, 11 / 16D);
    private static final AxisAlignedBB[] SIDES = {
            new AxisAlignedBB(5 / 16D, 0, 5 / 16D, 11 / 16D, 6 / 16D, 11 / 16D),
            new AxisAlignedBB(5 / 16D, 10 / 16D, 5 / 16D, 11 / 16D, 1, 11 / 16D),
            new AxisAlignedBB(5 / 16D, 5 / 16D, 0, 11 / 16D, 11 / 16D, 6 / 16D),
            new AxisAlignedBB(5 / 16D, 5 / 16D, 10 / 16D, 11 / 16D, 11 / 16D, 1),
            new AxisAlignedBB(0, 5 / 16D, 5 / 16D, 6 / 16D, 11 / 16D, 11 / 16D),
            new AxisAlignedBB(10 / 16D, 5 / 16D, 5 / 16D, 1, 11 / 16D, 11 / 16D)};

    static {
        for (EnumFacing f : EnumFacing.VALUES) DIRECTIONS[f.getIndex()] = PropertyBool.create(f.getName());
    }

    public BlockMatterPipe() {
        super(Material.IRON);
        setHardness(5.0F);
        setResistance(6.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setRegistryName(Replication.MOD_ID, "matter_network_pipe");
        setTranslationKey(Replication.MOD_ID + ".matter_network_pipe");
        setCreativeTab(Replication.TAB);
        IBlockState state = blockState.getBaseState();
        for (PropertyBool p : DIRECTIONS) state = state.withProperty(p, false);
        setDefaultState(state);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, DIRECTIONS);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing dir : EnumFacing.VALUES) state = state.withProperty(DIRECTIONS[dir.getIndex()], connects(world, pos, dir));
        return state;
    }

    public static boolean connects(IBlockAccess world, BlockPos pos, EnumFacing direction) {
        BlockPos other = pos.offset(direction);
        IBlockState relative = world.getBlockState(other);
        if (relative.getBlock() instanceof BlockMatterPipe) return true;
        if (relative.getBlock().getRegistryName() != null && relative.getBlock().getRegistryName().getNamespace().equals(Replication.MOD_ID)) {
            if (relative.getBlock() instanceof INetworkDirectionalConnection) return ((INetworkDirectionalConnection) relative.getBlock()).canConnect(world, other, relative, direction.getOpposite());
            return false;
        }
        TileEntity tile = world.getTileEntity(other);
        return tile != null && tile.hasCapability(CapabilityEnergy.ENERGY, direction.getOpposite());
    }

    @Override
    public boolean canConnect(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing direction) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileMatterPipe();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote) NetworkManager.get(world).addElement(pos);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) NetworkManager.get(world).removeElement(pos);
        super.breakBlock(world, pos, state);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        AxisAlignedBB box = CENTER;
        IBlockState actual = getActualState(state, source, pos);
        for (EnumFacing f : EnumFacing.VALUES) if (actual.getValue(DIRECTIONS[f.getIndex()])) box = box.union(SIDES[f.getIndex()]);
        return box;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> list, @Nullable Entity entity, boolean isActualState) {
        addCollisionBoxToList(pos, entityBox, list, CENTER);
        IBlockState actual = getActualState(state, world, pos);
        for (EnumFacing f : EnumFacing.VALUES) if (actual.getValue(DIRECTIONS[f.getIndex()])) addCollisionBoxToList(pos, entityBox, list, SIDES[f.getIndex()]);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}
