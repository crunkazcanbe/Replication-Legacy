package com.buuz135.replication.packet;

import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.network.NetworkManager;
import com.buuz135.replication.network.ReplicationTask;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketTaskCreate implements IMessage {
    private String network;
    private int amount;
    private ItemStack stack;
    private boolean parallelMode;
    private BlockPos source;

    public PacketTaskCreate() {
    }

    public PacketTaskCreate(String network, int amount, ItemStack stack, boolean parallelMode, BlockPos source) {
        this.network = network;
        this.amount = amount;
        this.stack = stack;
        this.parallelMode = parallelMode;
        this.source = source;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        network = ByteBufUtils.readUTF8String(buf);
        amount = buf.readInt();
        stack = ByteBufUtils.readItemStack(buf);
        parallelMode = buf.readBoolean();
        source = BlockPos.fromLong(buf.readLong());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, network);
        buf.writeInt(amount);
        ByteBufUtils.writeItemStack(buf, stack);
        buf.writeBoolean(parallelMode);
        buf.writeLong(source.toLong());
    }

    public static class Handler implements IMessageHandler<PacketTaskCreate, IMessage> {
        @Override
        public IMessage onMessage(PacketTaskCreate m, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (m.amount <= 0 || m.stack.isEmpty()) return;
                MatterNetwork network = NetworkManager.get(player.world).getNetwork(m.network);
                if (network == null) return;
                ReplicationTask task = new ReplicationTask(m.stack, m.amount, m.parallelMode ? ReplicationTask.Mode.MULTIPLE : ReplicationTask.Mode.SINGLE, m.source, false);
                network.getTaskManager().getPendingTasks().put(task.getUuid().toString(), task);
                network.onTaskValueChanged(task, player.world);
            });
            return null;
        }
    }
}
