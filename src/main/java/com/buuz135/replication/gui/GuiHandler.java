package com.buuz135.replication.gui;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.network.NetworkManager;
import com.buuz135.replication.tile.TileNetwork;
import com.buuz135.replication.tile.TileTerminal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

public class GuiHandler implements IGuiHandler {

    /** Network id of the last terminal opened on this client (sent along with the open-gui packet via the tile sync). */
    public static String clientTerminalNetwork = "";

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == ReplicationRegistry.GUI_TERMINAL && tile instanceof TileTerminal) {
            MatterNetwork network = ((TileTerminal) tile).getNetwork();
            if (network == null) return null;
            if (player instanceof EntityPlayerMP) {
                Replication.NETWORK.sendTo(new com.buuz135.replication.packet.PacketTerminalOpen(network.getId()), (EntityPlayerMP) player);
                network.sendFullSync(world, (EntityPlayerMP) player);
            }
            return new ContainerTerminal((TileTerminal) tile, player.inventory, network.getId());
        }
        if (tile instanceof TileNetwork) return new ContainerMachine((TileNetwork) tile, player.inventory);
        return null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return Replication.proxy.getClientGui(id, player, world, new BlockPos(x, y, z));
    }

    public static NetworkManager manager(World world) {
        return NetworkManager.get(world);
    }
}
