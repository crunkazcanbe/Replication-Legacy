package com.buuz135.replication.client.render;

import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.tile.TileChipStorage;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

public class ChipStorageRenderer extends TileEntitySpecialRenderer<TileChipStorage> {

    public static final IBakedModel[] CHIP_MODELS = new IBakedModel[8];

    @Override
    public void render(TileChipStorage te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        RenderUtil.rotateForFacing(BlockMachine.facing(te.getWorld(), te.getPos()));
        RenderUtil.setLight(te.getWorld(), te.getPos());
        for (int i = 0; i < te.chips.getSlots(); i++) if (!te.chips.getStackInSlot(i).isEmpty()) RenderUtil.renderModel(CHIP_MODELS[i]);
        GlStateManager.popMatrix();
    }
}
