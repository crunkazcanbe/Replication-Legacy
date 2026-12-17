package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import com.buuz135.replication.network.ReplicationTask;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.LinkedHashMap;

public class PacketTaskSync implements IMessage {
    private String network;
    private String task;
    private NBTTagCompound data;

    public PacketTaskSync() {
    }

    public PacketTaskSync(String network, String task, NBTTagCompound data) {
        this.network = network;
        this.task = task;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        network = ByteBufUtils.readUTF8String(buf);
        task = ByteBufUtils.readUTF8String(buf);
        data = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, network);
        ByteBufUtils.writeUTF8String(buf, task);
        ByteBufUtils.writeTag(buf, data);
    }

    public static class Handler implements IMessageHandler<PacketTaskSync, IMessage> {
        @Override
        public IMessage onMessage(PacketTaskSync m, MessageContext ctx) {
            Replication.proxy.runClient(() -> {
                ReplicationTask task = ReplicationTask.fromNBT(m.data);
                LinkedHashMap<String, ReplicationTask> map = ClientStorage.CLIENT_TASK_STORAGE.computeIfAbsent(m.network, s -> new LinkedHashMap<>());
                if (task.getCurrentAmount() >= task.getTotalAmount()) map.remove(m.task);
                else map.put(m.task, task);
                Replication.proxy.refreshTerminal(2);
            });
            return null;
        }
    }
}
