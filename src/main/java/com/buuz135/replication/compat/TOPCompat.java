package com.buuz135.replication.compat;

import com.buuz135.replication.Replication;
import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.tile.TileMatterTank;
import mcjty.theoneprobe.api.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import java.util.function.Function;

/** Upstream ships a Jade provider for the matter tank; The One Probe is the 1.12 equivalent. */
public class TOPCompat implements Function<ITheOneProbe, Void> {

    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(new IProbeInfoProvider() {
            @Override
            public String getID() {
                return Replication.MOD_ID + ":matter_tank";
            }

            @Override
            public void addProbeInfo(ProbeMode mode, IProbeInfo info, EntityPlayer player, World world, IBlockState state, IProbeHitData data) {
                TileEntity tile = world.getTileEntity(data.getPos());
                if (!(tile instanceof TileMatterTank)) return;
                TileMatterTank tank = (TileMatterTank) tile;
                MatterStack stack = tank.tank.getMatter();
                if (stack.isEmpty()) {
                    info.text("{*tooltip.replication.tank.matter*}{*tooltip.titanium.tank.empty*}");
                    return;
                }
                int color = 0xff000000 | stack.getMatterType().getColorRGB();
                info.text("{*tooltip.replication.tank.matter*}{*" + stack.getTranslationKey() + "*}");
                info.progress((long) stack.getAmount(), (long) tank.tank.getCapacity(), info.defaultProgressStyle()
                        .suffix(" matter").filledColor(color).alternateFilledColor(color).borderColor(0xff555555).numberFormat(NumberFormat.COMMAS));
            }
        });
        return null;
    }
}
