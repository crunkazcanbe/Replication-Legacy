package com.buuz135.replication.packet;

import com.buuz135.replication.Replication;
import com.buuz135.replication.gui.GuiHandler;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells the client which network the terminal it is about to open belongs to (upstream writes it into the open-menu buffer). */
public class PacketTerminalOpen implements IMessage {
    private String network;

    public PacketTerminalOpen() {
    }

    public PacketTerminalOpen(String network) {
        this.network = network;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        network = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, network);
    }

    public static class Handler implements IMessageHandler<PacketTerminalOpen, IMessage> {
        @Override
        public IMessage onMessage(PacketTerminalOpen m, MessageContext ctx) {
            GuiHandler.clientTerminalNetwork = m.network; // set on the netty thread before the open-gui packet is processed
            Replication.proxy.runClient(() -> {
                GuiHandler.clientTerminalNetwork = m.network;
                ClientStorage.CLIENT_TASK_STORAGE.remove(m.network);
            });
            return null;
        }
    }
}
