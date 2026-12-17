package com.buuz135.replication;

import com.buuz135.replication.block.*;
import com.buuz135.replication.item.*;
import com.buuz135.replication.tile.*;
import com.buuz135.replication.util.Sideness;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;

/** Same registry names as upstream ReplicationRegistry / Replication#initModules. */
@Mod.EventBusSubscriber(modid = Replication.MOD_ID)
public class ReplicationRegistry {

    public static final int GUI_MACHINE = 0;
    public static final int GUI_TERMINAL = 1;

    public static BlockMatterPipe MATTER_NETWORK_PIPE;
    public static BlockReplicator REPLICATOR;
    public static BlockMachine IDENTIFICATION_CHAMBER;
    public static BlockMachine DISINTEGRATOR;
    public static BlockMatterTank MATTER_TANK;
    public static BlockMachine REPLICATION_TERMINAL;
    public static BlockMachine CHIP_STORAGE;
    public static BlockMatterTank CREATIVE_MATTER_TANK;
    public static BlockResource DEEPSLATE_REPLICA_ORE;
    public static BlockResource REPLICA_BLOCK;
    public static BlockResource RAW_REPLICA_BLOCK;

    public static Item MEMORY_CHIP;
    public static Item CREATIVE_MEMORY_CHIP;
    public static Item MATTER_BLUEPRINT;
    public static Item RAW_REPLICA;
    public static Item REPLICA_INGOT;
    public static Item REPLICATOR_MOTOR;
    public static Item REPLICATOR_ENCLOSURE;

    public static SoundEvent TERMINAL_BUTTON;

    public static final List<Block> BLOCKS = new ArrayList<>();
    public static final List<Item> ITEMS = new ArrayList<>();

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        // order = upstream creative tab order
        MATTER_NETWORK_PIPE = add(new BlockMatterPipe());
        REPLICATOR = add(new BlockReplicator());
        IDENTIFICATION_CHAMBER = add(new BlockMachine("identification_chamber", TileIdentificationChamber::new, GUI_MACHINE,
                (dir, side) -> dir != EnumFacing.UP && (side == Sideness.BOTTOM || side == Sideness.BACK)));
        DISINTEGRATOR = add(new BlockMachine("disintegrator", TileDisintegrator::new, GUI_MACHINE,
                (dir, side) -> side == Sideness.BOTTOM || side == Sideness.BACK));
        MATTER_TANK = add(new BlockMatterTank("matter_tank", false));
        REPLICATION_TERMINAL = add(new BlockMachine("replication_terminal", TileTerminal::new, GUI_TERMINAL,
                (dir, side) -> side == Sideness.BACK).setBox(0, 0, 13, 16, 16, 16));
        CHIP_STORAGE = add(new BlockMachine("chip_storage", TileChipStorage::new, GUI_MACHINE,
                (dir, side) -> side == Sideness.BACK || dir == EnumFacing.DOWN).setBox(0, 0, 0, 16, 13, 16));
        CREATIVE_MATTER_TANK = add(new BlockMatterTank("creative_matter_tank", true));
        DEEPSLATE_REPLICA_ORE = add(new BlockResource("deepslate_replica_ore", 4.5F, 3.0F, true));
        REPLICA_BLOCK = add(new BlockResource("replica_block", 4.5F, 3.0F, false));
        RAW_REPLICA_BLOCK = add(new BlockResource("raw_replica_block", 5.0F, 6.0F, false));
        for (Block b : BLOCKS) event.getRegistry().register(b);

        GameRegistry.registerTileEntity(TileMatterPipe.class, new ResourceLocation(Replication.MOD_ID, "matter_network_pipe"));
        GameRegistry.registerTileEntity(TileReplicator.class, new ResourceLocation(Replication.MOD_ID, "replicator"));
        GameRegistry.registerTileEntity(TileIdentificationChamber.class, new ResourceLocation(Replication.MOD_ID, "identification_chamber"));
        GameRegistry.registerTileEntity(TileDisintegrator.class, new ResourceLocation(Replication.MOD_ID, "disintegrator"));
        GameRegistry.registerTileEntity(TileMatterTank.class, new ResourceLocation(Replication.MOD_ID, "matter_tank"));
        GameRegistry.registerTileEntity(TileTerminal.class, new ResourceLocation(Replication.MOD_ID, "replication_terminal"));
        GameRegistry.registerTileEntity(TileChipStorage.class, new ResourceLocation(Replication.MOD_ID, "chip_storage"));
    }

    private static <T extends Block> T add(T block) {
        BLOCKS.add(block);
        return block;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) {
            ItemBlock item = new ItemBlock(block);
            item.setRegistryName(block.getRegistryName());
            if (block instanceof BlockMatterTank) item.setMaxStackSize(1);
            ITEMS.add(item);
        }
        MEMORY_CHIP = addItem(new ItemMemoryChip());
        CREATIVE_MEMORY_CHIP = addItem(new ItemCreativeMemoryChip());
        MATTER_BLUEPRINT = addItem(new ItemMatterBlueprint());
        RAW_REPLICA = addItem(new ItemReplication("raw_replica"));
        REPLICA_INGOT = addItem(new ItemReplication("replica_ingot"));
        REPLICATOR_MOTOR = addItem(new ItemReplicatorUpgrade("replicator_motor", true));
        REPLICATOR_ENCLOSURE = addItem(new ItemReplicatorUpgrade("replicator_enclosure", false));
        for (Item item : ITEMS) event.getRegistry().register(item);

        // upstream item/block tags -> ore dictionary
        OreDictionary.registerOre("ingotReplica", REPLICA_INGOT);
        OreDictionary.registerOre("rawReplica", RAW_REPLICA);
        OreDictionary.registerOre("oreReplica", DEEPSLATE_REPLICA_ORE);
        OreDictionary.registerOre("blockReplica", REPLICA_BLOCK);
        OreDictionary.registerOre("blockRawReplica", RAW_REPLICA_BLOCK);
    }

    private static Item addItem(Item item) {
        ITEMS.add(item);
        return item;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        ResourceLocation rl = new ResourceLocation(Replication.MOD_ID, "terminal_button");
        TERMINAL_BUTTON = new SoundEvent(rl).setRegistryName(rl);
        event.getRegistry().register(TERMINAL_BUTTON);
    }
}
