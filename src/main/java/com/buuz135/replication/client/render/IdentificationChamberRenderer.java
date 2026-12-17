package com.buuz135.replication.client.render;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.tile.TileIdentificationChamber;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

public class IdentificationChamberRenderer extends TileEntitySpecialRenderer<TileIdentificationChamber> {

    private static final float[] GREEN = {23 / 255f, 229 / 255f, 23 / 255f};

    @Override
    public void render(TileIdentificationChamber te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        RenderUtil.rotateForFacing(BlockMachine.facing(te.getWorld(), te.getPos()));
        RenderUtil.setLight(te.getWorld(), te.getPos());
        GlStateManager.translate(0.5f, 0.375f, 0.5f);
        ItemStack stack = te.input.getStackInSlot(0);
        if (!stack.isEmpty()) {
            float scale = RenderUtil.isGui3d(stack) ? 0.75f : 0.4f;
            GlStateManager.pushMatrix();
            GlStateManager.scale(scale, scale, scale);
            RenderUtil.renderItem(stack);
            GlStateManager.popMatrix();
        }
        GlStateManager.translate(-0.5f, -0.375f, -0.5f);
        float progress = (te.getProgress() + partialTicks / 100f) / (float) ReplicationConfig.identificationChamber.MAX_PROGRESS;
        GlStateManager.translate(0, -0.2f - TileIdentificationChamber.LOWER_PROGRESS + TileIdentificationChamber.LOWER_PROGRESS * progress, 0);
        if (te.getProgress() > 0) {
            float reduction = 0.31f;
            GlStateManager.translate(reduction / 2f, 0, reduction / 2f);
            GlStateManager.scale(1 - reduction, 1, 1 - reduction);
            float a = (float) (0.8f + te.getWorld().rand.nextDouble() / 30d);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthFunc(GL11.GL_ALWAYS);
            GlStateManager.glLineWidth(5);
            RenderUtil.fullBright();
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            for (float i = 0; i <= 1.01f; i += 0.1f) {
                line(buf, i, 0, 1, i, a);
                line(buf, 0, i, i, 1, a);
            }
            tess.draw();
            GlStateManager.glLineWidth(1);
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            GlStateManager.disableBlend();
            GlStateManager.enableTexture2D();
        }
        GlStateManager.popMatrix();
    }

    private static void line(BufferBuilder buf, float xIn, float zIn, float xTo, float zTo, float a) {
        buf.pos(xIn, 1, zIn).color(GREEN[0], GREEN[1], GREEN[2], a).endVertex();
        buf.pos(zTo, 1, xTo).color(GREEN[0], GREEN[1], GREEN[2], a).endVertex();
    }
}
