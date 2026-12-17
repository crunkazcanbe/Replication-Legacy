package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class PacketPatternSync implements IMessage {
    private String network;
    private long pos;
    private List<ItemStack> stacks;

    public PacketPatternSync() {
    }

    public PacketPatternSync(String network, long pos, List<ItemStack> stacks) {
        this.network = network;
        this.pos = pos;
        this.stacks = stacks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        network = ByteBufUtils.readUTF8String(buf);
        pos = buf.readLong();
        int size = buf.readInt();
        stacks = new ArrayList<>();
        for (int i = 0; i < size; i++) stacks.add(ByteBufUtils.readItemStack(buf));
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, network);
        buf.writeLong(pos);
        buf.writeInt(stacks.size());
        for (ItemStack stack : stacks) ByteBufUtils.writeItemStack(buf, stack);
    }

    public static class Handler implements IMessageHandler<PacketPatternSync, IMessage> {
        @Override
        public IMessage onMessage(PacketPatternSync m, MessageContext ctx) {
            Replication.proxy.runClient(() -> {
                ClientStorage.CLIENT_PATTERN_STORAGE.computeIfAbsent(m.network, s -> new HashMap<>()).put(m.pos, m.stacks);
                Replication.proxy.refreshTerminal(0);
            });
            return null;
        }
    }
}
