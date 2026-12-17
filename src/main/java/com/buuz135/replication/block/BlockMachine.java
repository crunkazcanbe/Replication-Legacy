package com.buuz135.replication.block;

import com.buuz135.replication.Replication;
import com.buuz135.replication.network.NetworkManager;
import com.buuz135.replication.tile.TileNetwork;
import com.buuz135.replication.util.MachineInventory;
import com.buuz135.replication.util.Sideness;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.function.Supplier;

/** Titanium RotatableBlock (FOUR_WAY, property "subfacing") + network join/leave + GUI opening + inventory drops. */
public class BlockMachine extends Block implements INetworkDirectionalConnection, ITileEntityProvider {

    public static final PropertyDirection FACING = PropertyDirection.create("subfacing", EnumFacing.Plane.HORIZONTAL);

    public interface ConnectRule {
        boolean test(EnumFacing direction, Sideness sideness);
    }

    private final Supplier<TileEntity> tile;
    private final ConnectRule rule;
    private final int guiId;
    private AxisAlignedBB[] boxes; // indexed by horizontal index, null = full block

    public BlockMachine(String name, Supplier<TileEntity> tile, int guiId, ConnectRule rule) {
        super(Material.IRON);
        this.tile = tile;
        this.rule = rule;
        this.guiId = guiId;
        setHardness(5.0F);
        setResistance(6.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setRegistryName(Replication.MOD_ID, name);
        setTranslationKey(Replication.MOD_ID + "." + name);
        setCreativeTab(Replication.TAB);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    /** Box for a north-facing block in pixels; rotated for the other facings. */
    public BlockMachine setBox(double x1, double y1, double z1, double x2, double y2, double z2) {
        boxes = new AxisAlignedBB[4];
        for (EnumFacing f : EnumFacing.HORIZONTALS) boxes[f.getHorizontalIndex()] = rotate(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16, f);
        return this;
    }

    private static AxisAlignedBB rotate(double x1, double y1, double z1, double x2, double y2, double z2, EnumFacing f) {
        switch (f) {
            case SOUTH:
                return new AxisAlignedBB(1 - x2, y1, 1 - z2, 1 - x1, y2, 1 - z1);
            case EAST:
                return new AxisAlignedBB(1 - z2, y1, x1, 1 - z1, y2, x2);
            case WEST:
                return new AxisAlignedBB(z1, y1, 1 - x2, z2, y2, 1 - x1);
            default:
                return new AxisAlignedBB(x1, y1, z1, x2, y2, z2);
        }
    }

    public static EnumFacing facing(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getPropertyKeys().contains(FACING) ? state.getValue(FACING) : EnumFacing.NORTH;
    }

    @Override
    public boolean canConnect(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing direction) {
        EnumFacing facing = state.getPropertyKeys().contains(FACING) ? state.getValue(FACING) : EnumFacing.NORTH;
        return rule.test(direction, Sideness.of(direction, facing));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return tile.get();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote) NetworkManager.get(world).addElement(pos);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (!world.isRemote) {
            onBroken(world, pos, state, te);
            if (te != null) dropInventories(world, pos, te);
            NetworkManager.get(world).removeElement(pos);
        }
        super.breakBlock(world, pos, state);
    }

    protected void onBroken(World world, BlockPos pos, IBlockState state, @Nullable TileEntity te) {
    }

    /** Titanium drops every inventory component when the block breaks. */
    protected void dropInventories(World world, BlockPos pos, TileEntity te) {
        for (Class<?> c = te.getClass(); c != null && c != TileEntity.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (!MachineInventory.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    MachineInventory inv = (MachineInventory) field.get(te);
                    for (int i = 0; i < inv.getSlots(); i++) {
                        ItemStack stack = inv.getStackInSlot(i);
                        if (!stack.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                        inv.setStackInSlot(i, ItemStack.EMPTY);
                    }
                } catch (IllegalAccessException ignored) {
                }
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player.isSneaking() && !player.getHeldItem(hand).isEmpty()) return false;
        if (guiId < 0) return false;
        if (!world.isRemote && world.getTileEntity(pos) instanceof TileNetwork) player.openGui(Replication.instance, guiId, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block blockIn, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, blockIn, fromPos);
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof com.buuz135.replication.tile.TileReplicator) ((com.buuz135.replication.tile.TileReplicator) te).onNeighborChanged();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        if (boxes == null) return FULL_BLOCK_AABB;
        return boxes[state.getValue(FACING).getHorizontalIndex()];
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

    public static boolean horizontal(EnumFacing f) {
        return BlockHorizontal.FACING.getAllowedValues().contains(f);
    }
}
