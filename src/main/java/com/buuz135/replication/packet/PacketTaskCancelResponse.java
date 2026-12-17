package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketTaskCancelResponse implements IMessage {
    private String task;
    private String network;

    public PacketTaskCancelResponse() {
    }

    public PacketTaskCancelResponse(String task, String network) {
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

    public static class Handler implements IMessageHandler<PacketTaskCancelResponse, IMessage> {
        @Override
        public IMessage onMessage(PacketTaskCancelResponse m, MessageContext ctx) {
            Replication.proxy.runClient(() -> {
                if (ClientStorage.CLIENT_TASK_STORAGE.containsKey(m.network)) ClientStorage.CLIENT_TASK_STORAGE.get(m.network).remove(m.task);
                Replication.proxy.refreshTerminal(2);
            });
            return null;
        }
    }
}
