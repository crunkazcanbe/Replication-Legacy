package com.buuz135.replication.client.render;

import com.buuz135.replication.block.BlockReplicator;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.tile.TileReplicator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

public class ReplicatorRenderer extends TileEntitySpecialRenderer<TileReplicator> {

    public static IBakedModel PLATE;
    public static IBakedModel ENCLOSURE;

    @Override
    public void render(TileReplicator te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockReplicator)) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        RenderUtil.rotateForFacing(state.getValue(BlockReplicator.FACING));
        RenderUtil.setLight(te.getWorld(), te.getPos());

        float[] color = {1f, 1f, 1f, 0f};
        if (!te.craftingStack.isEmpty() && te.action == 0) {
            MatterCompound compound = ClientReplicationCalculation.getMatterCompound(te.craftingStack);
            if (compound != null) {
                double total = 0;
                for (MatterValue v : compound.getValues().values()) total += v.getAmount();
                double current = te.progress / (float) Math.max(1, te.getMaxProgress()) * 1.4;
                double progressTotal = 0;
                for (MatterValue v : compound.getValues().values()) {
                    if ((progressTotal + v.getAmount()) / total >= current) {
                        color = v.getMatter().getColor().get();
                        break;
                    }
                    progressTotal += v.getAmount();
                }
            }
        }
        if (color[3] != 0) renderPlane(2 / 16f, 1 / 16f + 0.15f, 2 / 16f, 14 / 16f, 12 / 16f, color[0], color[1], color[2], 0.75f);

        GlStateManager.pushMatrix();
        float progress = (te.progress + partialTicks / 100f) / (float) Math.max(1, te.getMaxProgress());
        GlStateManager.translate(0, -TileReplicator.LOWER_PROGRESS + TileReplicator.LOWER_PROGRESS * Math.min(1, progress) - 0.001f, 0);
        RenderUtil.renderModel(PLATE);
        GlStateManager.translate(0.5f, 0.56f, 0.45f);
        float scale = RenderUtil.isGui3d(te.craftingStack) ? 0.75f : 0.4f;
        GlStateManager.scale(scale, scale, scale);
        if (te.action == 0 && !te.isCurrentTaskAFailure) RenderUtil.renderItem(te.craftingStack);
        GlStateManager.popMatrix();

        if (state.getValue(BlockReplicator.HAS_ENCLOSURE) && ENCLOSURE != null) {
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthMask(false);
            RenderUtil.renderModel(ENCLOSURE);
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
        }
        GlStateManager.popMatrix();
    }

    private static void renderPlane(float x1, float y, float z1, float x2, float z2, float r, float g, float b, float a) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableCull();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(x1, y, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y, z2).color(r, g, b, a).endVertex();
        buf.pos(x2, y, z2).color(r, g, b, a).endVertex();
        buf.pos(x2, y, z1).color(r, g, b, a).endVertex();
        tess.draw();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }
}
