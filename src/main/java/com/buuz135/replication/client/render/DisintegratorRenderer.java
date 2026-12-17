package com.buuz135.replication.client.render;

import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.tile.TileDisintegrator;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;

public class DisintegratorRenderer extends TileEntitySpecialRenderer<TileDisintegrator> {

    public static IBakedModel BLADE;

    @Override
    public void render(TileDisintegrator te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        RenderUtil.rotateForFacing(BlockMachine.facing(te.getWorld(), te.getPos()));
        RenderUtil.setLight(te.getWorld(), te.getPos());
        GlStateManager.translate(0.5f, 0.505f, 0.38f);
        float speed = 20F;
        long time = te.getWorld().getTotalWorldTime() % 36000;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, -0.505f, 0);
        GlStateManager.rotate((time % (360f / speed)) * speed + partialTicks, 0, 1, 0);
        RenderUtil.renderModel(BLADE);
        GlStateManager.popMatrix();
        for (int i = 0; i < te.input.getSlots(); i++) {
            ItemStack stack = te.input.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            float scale = RenderUtil.isGui3d(stack) ? 0.475f : 0.3f;
            GlStateManager.pushMatrix();
            GlStateManager.rotate((360 / 3F) * i, 0, 1, 0);
            GlStateManager.rotate((time % (360 / speed)) * speed + partialTicks, 0, 1, 0);
            GlStateManager.rotate((time % 360 + (360 / 3F * (i + 1))) + partialTicks, 0, 0, 1);
            GlStateManager.translate(0, -0.05, -0.2);
            GlStateManager.scale(scale, scale, scale);
            RenderUtil.renderItem(stack);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }
}
