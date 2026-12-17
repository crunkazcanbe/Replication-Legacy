package com.buuz135.replication.packet;

import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.network.NetworkManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketTaskCancel implements IMessage {
    private String task;
    private String network;

    public PacketTaskCancel() {
    }

    public PacketTaskCancel(String task, String network) {
        this.task = task;
        this.network = network;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        task = ByteBufUtils.readUTF8String(buf);
        network = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, task);
        ByteBufUtils.writeUTF8String(buf, network);
    }

    public static class Handler implements IMessageHandler<PacketTaskCancel, IMessage> {
        @Override
        public IMessage onMessage(PacketTaskCancel m, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                MatterNetwork network = NetworkManager.get(player.world).getNetwork(m.network);
                if (network != null) network.cancelTask(m.task, player.world);
            });
            return null;
        }
    }
}
