package com.buuz135.replication.compat;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.client.gui.GuiMachine;
import com.buuz135.replication.client.gui.GuiTerminal;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.ISubtypeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import mezz.jei.api.gui.IGhostIngredientHandler;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Upstream JEICompat: tank/blueprint subtypes + terminal exclusion areas; also R/U on terminal items and JEI ghost drag into the replicator's infinite slot. */
@JEIPlugin
public class JEICompat implements IModPlugin {

    @Override
    public void registerItemSubtypes(ISubtypeRegistry registry) {
        registry.registerSubtypeInterpreter(Item.getItemFromBlock(ReplicationRegistry.MATTER_TANK), stack -> stack.hasTagCompound() ? stack.getTagCompound().getCompoundTag("BlockEntityTag").toString() : "");
        registry.registerSubtypeInterpreter(Item.getItemFromBlock(ReplicationRegistry.CREATIVE_MATTER_TANK), stack -> stack.hasTagCompound() ? stack.getTagCompound().getCompoundTag("BlockEntityTag").toString() : "");
        registry.registerSubtypeInterpreter(ReplicationRegistry.MATTER_BLUEPRINT, stack -> {
            if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey("Blueprint")) return "empty";
            NBTTagCompound bp = stack.getTagCompound().getCompoundTag("Blueprint");
            return bp.getCompoundTag("Item").getString("id") + "@" + bp.getCompoundTag("Item").getShort("Damage") + ":" + bp.getDouble("Progress");
        });
    }

    @Override
    public void register(IModRegistry registry) {
        registry.addAdvancedGuiHandlers(new IAdvancedGuiHandler<GuiTerminal>() {
            @Override
            public Class<GuiTerminal> getGuiContainerClass() {
                return GuiTerminal.class;
            }

            @Nullable
            @Override
            public List<Rectangle> getGuiExtraAreas(GuiTerminal gui) {
                return gui.getExtraAreas();
            }

            @Nullable
            @Override
            public Object getIngredientUnderMouse(GuiTerminal gui, int mouseX, int mouseY) {
                ItemStack stack = gui.getStackUnderMouse(mouseX, mouseY);
                return stack.isEmpty() ? null : stack;
            }
        }, new IAdvancedGuiHandler<GuiMachine>() {
            @Override
            public Class<GuiMachine> getGuiContainerClass() {
                return GuiMachine.class;
            }

            @Nullable
            @Override
            public List<Rectangle> getGuiExtraAreas(GuiMachine gui) {
                Rectangle r = gui.extraArea();
                return r == null ? null : Collections.singletonList(r);
            }
        });
        registry.addGhostIngredientHandler(GuiMachine.class, new IGhostIngredientHandler<GuiMachine>() {
            @Override
            public <I> List<Target<I>> getTargets(GuiMachine gui, I ingredient, boolean doStart) {
                List<Target<I>> targets = new ArrayList<>();
                if (!gui.isReplicator() || !(ingredient instanceof ItemStack) || ClientReplicationCalculation.getMatterCompound((ItemStack) ingredient) == null) return targets;
                targets.add(new Target<I>() {
                    @Override
                    public Rectangle getArea() {
                        return new Rectangle(gui.getGuiLeft() + 43, gui.getGuiTop() + 28, 18, 18);
                    }

                    @Override
                    public void accept(I ingredient) {
                        gui.setReplicatorFilter((ItemStack) ingredient);
                    }
                });
                return targets;
            }

            @Override
            public void onComplete() {
            }
        });
    }
}
