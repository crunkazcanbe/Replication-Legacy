package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import com.buuz135.replication.api.MatterType;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.HashMap;

public class PacketMatterSync implements IMessage {
    private String network;
    private long amount;
    private MatterType type;

    public PacketMatterSync() {
    }

    public PacketMatterSync(String network, long amount, MatterType type) {
        this.network = network;
        this.amount = amount;
        this.type = type;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        network = ByteBufUtils.readUTF8String(buf);
        amount = buf.readLong();
        type = MatterType.values()[buf.readByte()];
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, network);
        buf.writeLong(amount);
        buf.writeByte(type.ordinal());
    }

    public static class Handler implements IMessageHandler<PacketMatterSync, IMessage> {
        @Override
        public IMessage onMessage(PacketMatterSync m, MessageContext ctx) {
            Replication.proxy.runClient(() -> {
                ClientStorage.CLIENT_MATTER_STORAGE.computeIfAbsent(m.network, s -> new HashMap<>()).put(m.type, m.amount);
                Replication.proxy.refreshTerminal(1);
            });
            return null;
        }
    }
}
