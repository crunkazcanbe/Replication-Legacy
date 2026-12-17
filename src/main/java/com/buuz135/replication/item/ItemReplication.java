package com.buuz135.replication.item;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Titanium BasicItem: plain tooltip details (key null) and "hold Shift" details. */
public class ItemReplication extends Item {

    public ItemReplication(String name) {
        setRegistryName(Replication.MOD_ID, name);
        setTranslationKey(Replication.MOD_ID + "." + name);
        setCreativeTab(Replication.TAB);
    }

    public boolean hasShiftDetails() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public void addTooltipDetails(boolean shift, ItemStack stack, List<String> tooltip) {
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        addTooltipDetails(false, stack, tooltip);
        if (hasShiftDetails()) {
            if (GuiScreen.isShiftKeyDown()) addTooltipDetails(true, stack, tooltip);
            else
                tooltip.add(TextFormatting.GRAY + I18n.format("tooltip.titanium.hold_moreinfo", TextFormatting.YELLOW + "Shift" + TextFormatting.GRAY));
        }
    }
}
