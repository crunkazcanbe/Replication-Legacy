package com.buuz135.replication.client.render;

import com.buuz135.replication.Replication;
import com.buuz135.replication.block.BlockMatterPipe;
import com.buuz135.replication.tile.TileMatterPipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;

/**
 * The glowing matter core inside the pipes. Upstream uses a core shader (simplex-noise warped, world-space UVs on
 * shader.png); 1.12 has no core shaders, so three additive world-space layers of the same texture drift against each
 * other to get the same swirling green look.
 */
public class MatterPipeRenderer extends TileEntitySpecialRenderer<TileMatterPipe> {

    private static final ResourceLocation SHADER = new ResourceLocation(Replication.MOD_ID, "textures/block/shader.png");
    private static final float MIN = 6 / 16F, MAX = 10 / 16F;
    private static final float[][] LAYERS = {{0.55f, 1.0f, 0.55f, 0.9f}, {0.25f, 0.95f, 0.75f, 0.55f}, {0.35f, 0.75f, 1.0f, 0.4f}};

    @Override
    public void render(TileMatterPipe te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        boolean[] c = new boolean[6];
        for (EnumFacing f : EnumFacing.VALUES) c[f.getIndex()] = BlockMatterPipe.connects(te.getWorld(), te.getPos(), f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        Minecraft.getMinecraft().getTextureManager().bindTexture(SHADER);
        RenderHelper.disableStandardItemLighting();
        RenderUtil.fullBright();
        GlStateManager.enableBlend();
        GlStateManager.disableLighting();
        float time = (te.getWorld().getTotalWorldTime() % 2400 + partialTicks) / 20f;
        BlockPos p = te.getPos();
        for (int layer = 0; layer < LAYERS.length; layer++) {
            if (layer == 0) GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            else GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            float off = (float) (Math.sin(time * (0.6 + layer * 0.35) + layer) * 0.35);
            float off2 = (float) (Math.cos(time * (0.45 + layer * 0.3) + layer * 2) * 0.35);
            float scale = 1f + layer * 0.37f;
            float[] col = LAYERS[layer];
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder b = tess.getBuffer();
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            box(b, MIN, MIN, MIN, MAX, MAX, MAX, c, p, off, off2, scale, col, -1);
            for (EnumFacing f : EnumFacing.VALUES) {
                if (!c[f.getIndex()]) continue;
                float[] arm = arm(f);
                box(b, arm[0], arm[1], arm[2], arm[3], arm[4], arm[5], null, p, off, off2, scale, col, f.getIndex());
            }
            tess.draw();
        }
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private static float[] arm(EnumFacing f) {
        switch (f) {
            case DOWN:
                return new float[]{MIN, 0, MIN, MAX, MIN, MAX};
            case UP:
                return new float[]{MIN, MAX, MIN, MAX, 1, MAX};
            case NORTH:
                return new float[]{MIN, MIN, 0, MAX, MAX, MIN};
            case SOUTH:
                return new float[]{MIN, MIN, MAX, MAX, MAX, 1};
            case WEST:
                return new float[]{0, MIN, MIN, MIN, MAX, MAX};
            default:
                return new float[]{MAX, MIN, MIN, 1, MAX, MAX};
        }
    }

    /** Box faces, skipping the faces that open into a connected arm (centre) or the arm's own inner/outer cap. */
    private static void box(BufferBuilder b, float x1, float y1, float z1, float x2, float y2, float z2, boolean[] skipCentre, BlockPos p,
                            float off, float off2, float s, float[] col, int armDir) {
        float r = col[0], g = col[1], bl = col[2], a = col[3];
        float px = p.getX(), py = p.getY(), pz = p.getZ();
        // up
        if (face(skipCentre, armDir, EnumFacing.UP)) {
            quad(b, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, (px + x1) * s + off, (pz + z2) * s + off2, (px + x2) * s + off, (pz + z1) * s + off2, r, g, bl, a);
        }
        if (face(skipCentre, armDir, EnumFacing.DOWN)) {
            quad(b, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, (px + x1) * s + off, (pz + z1) * s + off2, (px + x2) * s + off, (pz + z2) * s + off2, r, g, bl, a);
        }
        if (face(skipCentre, armDir, EnumFacing.NORTH)) {
            quad(b, x2, y2, z1, x2, y1, z1, x1, y1, z1, x1, y2, z1, (px + x2) * s + off, (py + y2) * s + off2, (px + x1) * s + off, (py + y1) * s + off2, r, g, bl, a);
        }
        if (face(skipCentre, armDir, EnumFacing.SOUTH)) {
            quad(b, x1, y2, z2, x1, y1, z2, x2, y1, z2, x2, y2, z2, (px + x1) * s + off, (py + y2) * s + off2, (px + x2) * s + off, (py + y1) * s + off2, r, g, bl, a);
        }
        if (face(skipCentre, armDir, EnumFacing.WEST)) {
            quad(b, x1, y2, z1, x1, y1, z1, x1, y1, z2, x1, y2, z2, (pz + z1) * s + off, (py + y2) * s + off2, (pz + z2) * s + off, (py + y1) * s + off2, r, g, bl, a);
        }
        if (face(skipCentre, armDir, EnumFacing.EAST)) {
            quad(b, x2, y2, z2, x2, y1, z2, x2, y1, z1, x2, y2, z1, (pz + z2) * s + off, (py + y2) * s + off2, (pz + z1) * s + off, (py + y1) * s + off2, r, g, bl, a);
        }
    }

    private static boolean face(boolean[] centre, int armDir, EnumFacing face) {
        if (centre != null) return !centre[face.getIndex()];
        // an arm never draws its two caps along its own axis
        return EnumFacing.byIndex(armDir).getAxis() != face.getAxis();
    }

    /** Quad with a rectangular UV mapped over its 4 corners (TL, BL, BR, TR order matching the vertex order). */
    private static void quad(BufferBuilder b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                             float u1, float v1, float u2, float v2, float r, float g, float bl, float a) {
        b.pos(ax, ay, az).tex(u1, v1).color(r, g, bl, a).endVertex();
        b.pos(bx, by, bz).tex(u1, v2).color(r, g, bl, a).endVertex();
        b.pos(cx, cy, cz).tex(u2, v2).color(r, g, bl, a).endVertex();
        b.pos(dx, dy, dz).tex(u2, v1).color(r, g, bl, a).endVertex();
    }
}
