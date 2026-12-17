package com.buuz135.replication.client.render;

import com.buuz135.replication.Replication;
import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.tile.TileMatterTank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

public class MatterTankRenderer extends TileEntitySpecialRenderer<TileMatterTank> {

    @Override
    public void render(TileMatterTank te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        MatterStack stack = te.tank.getMatter();
        if (stack.isEmpty()) return;
        double padding = 0.2;
        double fill = Math.min(stack.getAmount(), te.tank.getCapacity()) / te.tank.getCapacity();
        float x1 = (float) padding, x2 = (float) (1 - padding), y1 = 0.255f, y2 = (float) (0.255 + fill * 0.5), z1 = (float) padding, z2 = (float) (1 - padding);
        TextureAtlasSprite still = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(Replication.MOD_ID + ":block/matter");
        float[] c = stack.getMatterType().getColor().get();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        RenderHelper.disableStandardItemLighting();
        RenderUtil.fullBright();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder b = tess.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        float u1 = still.getInterpolatedU(x1 * 16), u2 = still.getInterpolatedU(x2 * 16);
        float tv1 = still.getInterpolatedV(z1 * 16), tv2 = still.getInterpolatedV(z2 * 16);
        // top
        b.pos(x1, y2, z2).tex(u1, tv2).color(c[0], c[1], c[2], c[3]).endVertex();
        b.pos(x2, y2, z2).tex(u2, tv2).color(c[0], c[1], c[2], c[3]).endVertex();
        b.pos(x2, y2, z1).tex(u2, tv1).color(c[0], c[1], c[2], c[3]).endVertex();
        b.pos(x1, y2, z1).tex(u1, tv1).color(c[0], c[1], c[2], c[3]).endVertex();
        float v1 = still.getInterpolatedV(y1 * 16), v2 = still.getInterpolatedV(y2 * 16);
        // four sides
        float[][] sides = {{x1, z2, x2, z2}, {x2, z2, x2, z1}, {x2, z1, x1, z1}, {x1, z1, x1, z2}};
        for (float[] s : sides) {
            b.pos(s[2], y1, s[3]).tex(u2, v1).color(c[0], c[1], c[2], c[3]).endVertex();
            b.pos(s[2], y2, s[3]).tex(u2, v2).color(c[0], c[1], c[2], c[3]).endVertex();
            b.pos(s[0], y2, s[1]).tex(u1, v2).color(c[0], c[1], c[2], c[3]).endVertex();
            b.pos(s[0], y1, s[1]).tex(u1, v1).color(c[0], c[1], c[2], c[3]).endVertex();
        }
        tess.draw();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
