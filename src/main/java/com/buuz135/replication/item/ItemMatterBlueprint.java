package com.buuz135.replication.item;

import com.buuz135.replication.api.IMatterPatternModifier;
import com.buuz135.replication.tile.TileChipStorage;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.text.DecimalFormat;
import java.util.List;

/** Holds {Blueprint: {Item, Progress}}; sneak + right click a Chip Storage to write it straight onto a chip. */
public class ItemMatterBlueprint extends ItemReplication {

    public ItemMatterBlueprint() {
        super("matter_blueprint");
        setMaxStackSize(1);
    }

    public static ItemStack create(ItemStack contents, double progress, ItemStack blueprint) {
        NBTTagCompound tag = new NBTTagCompound();
        ItemStack copy = contents.copy();
        copy.setCount(1);
        tag.setTag("Item", copy.writeToNBT(new NBTTagCompound()));
        tag.setDouble("Progress", progress);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("Blueprint", tag);
        blueprint.setTagCompound(root);
        return blueprint;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addTooltipDetails(boolean shift, ItemStack stack, List<String> tooltip) {
        if (shift) return;
        if (stack.hasTagCompound() && stack.getTagCompound().hasKey("Blueprint")) {
            NBTTagCompound bp = stack.getTagCompound().getCompoundTag("Blueprint");
            ItemStack item = new ItemStack(bp.getCompoundTag("Item"));
            tooltip.add(TextFormatting.GOLD + I18n.format("relocation.blueprint.contains_information") + TextFormatting.WHITE
                    + new DecimalFormat("##.##").format(bp.getDouble("Progress") * 100) + TextFormatting.DARK_AQUA + "% " + TextFormatting.RESET + item.getDisplayName());
        } else {
            tooltip.add(TextFormatting.GRAY + I18n.format("relocation.blueprint.not_found"));
        }
        tooltip.add("");
        tooltip.add(TextFormatting.GRAY + I18n.format("relocation.blueprint.use_on_chip_storage"));
    }

    @SuppressWarnings("unchecked")
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.hasTagCompound() && held.getTagCompound().hasKey("Blueprint")) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileChipStorage) {
                if (world.isRemote) return EnumActionResult.SUCCESS;
                NBTTagCompound bp = held.getTagCompound().getCompoundTag("Blueprint");
                ItemStack item = new ItemStack(bp.getCompoundTag("Item"));
                TileChipStorage storage = (TileChipStorage) tile;
                for (int i = 0; i < storage.chips.getSlots(); i++) {
                    ItemStack chip = storage.chips.getStackInSlot(i);
                    if (!chip.isEmpty() && chip.getItem() instanceof IMatterPatternModifier) {
                        IMatterPatternModifier.ModifierAction returned = ((IMatterPatternModifier<ItemStack>) chip.getItem()).addPattern(world, chip, item, (float) bp.getDouble("Progress"));
                        if (returned != null && returned.getPattern() != null) {
                            held.shrink(1);
                            storage.onChipsEdited();
                            return EnumActionResult.SUCCESS;
                        }
                    }
                }
            }
        }
        return EnumActionResult.PASS;
    }
}
