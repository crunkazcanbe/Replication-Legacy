package com.buuz135.replication.command;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.buuz135.replication.item.ItemMatterBlueprint;
import com.buuz135.replication.util.ItemKeys;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

/** /replication dump-inventory | dump-missing | dump-missing-common-tags | export-to-csv | create-blueprint-using-hand <progress> */
public class CommandReplication extends CommandBase {

    private static final Logger LOGGER = LogManager.getLogger("REPLICATION-MISSING-DUMP");

    @Override
    public String getName() {
        return "replication";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/replication <dump-inventory|dump-missing|dump-missing-common-tags|export-to-csv|create-blueprint-using-hand <progress>>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        String sub = args[0];
        if (!sub.equals("export-to-csv") && !sender.canUseCommand(4, getName())) throw new CommandException("commands.generic.permission");
        switch (sub) {
            case "dump-inventory": {
                EntityPlayerMP player = getCommandSenderAsPlayer(sender);
                LOGGER.info(player.inventory.mainInventory.stream().filter(s -> !s.isEmpty()).map(ItemKeys::key).collect(Collectors.joining(", ")));
                break;
            }
            case "dump-missing": {
                List<String> missing = new ArrayList<>();
                for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
                    if (item.getRegistryName() == null || !item.getRegistryName().getNamespace().equals("minecraft")) continue;
                    NonNullList<ItemStack> subs = NonNullList.create();
                    item.getSubItems(CreativeTabs.SEARCH, subs);
                    for (ItemStack s : subs) {
                        String path = item.getRegistryName().getPath();
                        if (path.contains("_ore") || path.contains("spawn_egg") || path.contains("_bucket") || path.contains("shulker_box")) continue;
                        if (ReplicationCalculation.getMatterCompound(s) == null) missing.add(ItemKeys.key(s));
                    }
                }
                missing.forEach(LOGGER::info);
                LOGGER.info("WE ARE TOTAL MISSING " + missing.size() + " items");
                sender.sendMessage(new TextComponentString("Dumped missing items to log"));
                break;
            }
            case "dump-missing-common-tags": {
                LOGGER.info("MISSING COMMON TAGS");
                for (String name : OreDictionary.getOreNames()) {
                    boolean any = false;
                    for (ItemStack s : OreDictionary.getOres(name, false)) if (ReplicationCalculation.getMatterCompound(ItemKeys.expand(s).isEmpty() ? s : ItemKeys.expand(s).get(0)) != null) any = true;
                    if (!any) LOGGER.info(name);
                }
                LOGGER.info("--------------------------------------------");
                sender.sendMessage(new TextComponentString("Dumped missing common tags to log"));
                break;
            }
            case "export-to-csv": {
                Map<String, com.buuz135.replication.calculation.MatterCompound> values = new LinkedHashMap<>(ReplicationCalculation.RESOLVED);
                new Thread(() -> {
                    try {
                        ReplicationCalculation.exportCsv(new File("replication-matter-data.csv"), values);
                        server.addScheduledTask(() -> sender.sendMessage(new TextComponentString("Exported to file replication-matter-data.csv in your instance folder")));
                    } catch (Exception e) {
                        LOGGER.error("CSV export failed", e);
                    }
                }).start();
                break;
            }
            case "create-blueprint-using-hand": {
                if (args.length < 2) throw new WrongUsageException(getUsage(sender));
                double progress = parseDouble(args[1], 0D, 1D);
                EntityPlayerMP player = getCommandSenderAsPlayer(sender);
                ItemStack main = player.getHeldItemMainhand().copy();
                if (!main.isEmpty()) {
                    main.setCount(1);
                    ItemHandlerHelper.giveItemToPlayer(player, ItemMatterBlueprint.create(main, progress, new ItemStack(ReplicationRegistry.MATTER_BLUEPRINT)));
                }
                break;
            }
            default:
                throw new WrongUsageException(getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, "dump-inventory", "dump-missing", "dump-missing-common-tags", "export-to-csv", "create-blueprint-using-hand");
        return Collections.emptyList();
    }
}
