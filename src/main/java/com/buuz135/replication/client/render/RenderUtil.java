package com.buuz135.replication.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.model.pipeline.LightUtil;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public final class RenderUtil {
    private RenderUtil() {
    }

    /** Rotation every upstream renderer applies for the horizontal facing. */
    public static void rotateForFacing(EnumFacing facing) {
        if (facing == EnumFacing.EAST) {
            GlStateManager.translate(1, 0, 0);
            GlStateManager.rotate(-90, 0, 1, 0);
        } else if (facing == EnumFacing.SOUTH) {
            GlStateManager.translate(1, 0, 1);
            GlStateManager.rotate(-180, 0, 1, 0);
        } else if (facing == EnumFacing.WEST) {
            GlStateManager.translate(0, 0, 1);
            GlStateManager.rotate(90, 0, 1, 0);
        }
    }

    public static void setLight(World world, BlockPos pos) {
        int light = world.getCombinedLight(pos, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536f);
    }

    public static void fullBright() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    public static void renderModel(IBakedModel model) {
        if (model == null) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        RenderHelper.disableStandardItemLighting();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buffer = tess.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, 0));
        for (EnumFacing f : EnumFacing.VALUES) quads.addAll(model.getQuads(null, f, 0));
        for (BakedQuad quad : quads) LightUtil.renderQuadColor(buffer, quad, 0xFFFFFFFF);
        tess.draw();
        RenderHelper.enableStandardItemLighting();
    }

    public static void renderItem(ItemStack stack) {
        if (stack.isEmpty()) return;
        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.popMatrix();
    }

    public static boolean isGui3d(ItemStack stack) {
        IBakedModel model = Minecraft.getMinecraft().getRenderItem().getItemModelWithOverrides(stack, null, null);
        return model.isGui3d();
    }
}
