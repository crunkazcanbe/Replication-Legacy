package com.buuz135.replication.packet;

import com.buuz135.replication.tile.TileNetwork;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Titanium ButtonClickNetworkMessage: (pos, button id, extra data) -> tile.handleButtonMessage. */
public class PacketButton implements IMessage {
    private BlockPos pos;
    private int id;
    private NBTTagCompound data;

    public PacketButton() {
    }

    public PacketButton(BlockPos pos, int id, NBTTagCompound data) {
        this.pos = pos;
        this.id = id;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        id = buf.readInt();
        data = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeInt(id);
        ByteBufUtils.writeTag(buf, data == null ? new NBTTagCompound() : data);
    }

    public static class Handler implements IMessageHandler<PacketButton, IMessage> {
        @Override
        public IMessage onMessage(PacketButton message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!player.world.isBlockLoaded(message.pos) || player.getDistanceSq(message.pos) > 64 * 64) return;
                TileEntity tile = player.world.getTileEntity(message.pos);
                if (tile instanceof TileNetwork) ((TileNetwork) tile).handleButtonMessage(message.id, player, message.data == null ? new NBTTagCompound() : message.data);
            });
            return null;
        }
    }
}
