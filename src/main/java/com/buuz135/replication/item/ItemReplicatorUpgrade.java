package com.buuz135.replication.item;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.block.BlockReplicator;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** Replicator Motor and Replicator Enclosure: sneak + right click a Replicator to fit them. */
public class ItemReplicatorUpgrade extends ItemReplication {

    private final boolean motor;

    public ItemReplicatorUpgrade(String name, boolean motor) {
        super(name);
        this.motor = motor;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        PropertyBool prop = motor ? BlockReplicator.HAS_MOTOR : BlockReplicator.HAS_ENCLOSURE;
        if (state.getBlock() instanceof BlockReplicator && !state.getValue(prop)) {
            if (!world.isRemote) {
                world.setBlockState(pos, state.withProperty(prop, true), 3);
                player.getHeldItem(hand).shrink(1);
            }
            player.swingArm(hand);
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addTooltipDetails(boolean shift, ItemStack stack, List<String> tooltip) {
        if (shift) return;
        if (motor) {
            tooltip.add(TextFormatting.GRAY + I18n.format("tooltip.replication_motor.variable"));
        } else {
            tooltip.add(TextFormatting.GRAY + I18n.format("tooltip.replication_enclosure.speed", (int) (100 - ReplicationConfig.replicator.ENCLOSURE_SPEED_MULTIPLIER * 100) + "%"));
            tooltip.add(TextFormatting.GRAY + I18n.format("tooltip.replication_enclosure.energy", (int) Math.round(ReplicationConfig.replicator.ENCLOSURE_POWER_MULTIPLIER * 100 - 100) + "%"));
        }
    }
}
