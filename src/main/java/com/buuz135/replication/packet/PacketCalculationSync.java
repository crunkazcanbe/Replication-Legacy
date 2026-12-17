package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** All calculated matter values, gzip-compressed (can hold thousands of entries in a big pack). */
public class PacketCalculationSync implements IMessage {
    public NBTTagCompound data;

    public PacketCalculationSync() {
    }

    public PacketCalculationSync(NBTTagCompound data) {
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        byte[] bytes = new byte[buf.readInt()];
        buf.readBytes(bytes);
        try {
            data = CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            data = new NBTTagCompound();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            CompressedStreamTools.writeCompressed(data, out);
        } catch (IOException ignored) {
        }
        byte[] bytes = out.toByteArray();
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    public static class Handler implements IMessageHandler<PacketCalculationSync, IMessage> {
        @Override
        public IMessage onMessage(PacketCalculationSync m, MessageContext ctx) {
            Replication.proxy.onCalculationSync(m.data);
            return null;
        }
    }
}
